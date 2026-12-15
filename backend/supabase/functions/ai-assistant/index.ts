// Rafto Secure AI Assistant Proxy (Supabase Edge Function - Deno)
// Supports Google Gemini (default) and Groq via AI_PROVIDER env var.
// Never exposes API keys to the Android client.

import { serve } from "https://deno.land/std@0.224.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.45.0";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

interface AiRequestBody {
  message: string;
  language?: "en" | "hi" | "hinglish";
  action?: "chat" | "translate";
  targetLang?: string;
  imageBase64?: string;
  imageMimeType?: string;
  localContextSummary?: Record<string, unknown>;
}

const SYSTEM_PROMPT = `You are Rafto AI, a transport business assistant for Indian goods vehicle owners and drivers.
You support English, Hindi (Devanagari), and Hinglish.
STRICT RULES:
1. Never invent or guess financial numbers. Only cite numbers present in the provided VERIFIED_BUSINESS_CONTEXT.
2. If data is missing or insufficient (e.g., mileage or loan details), clearly state what is missing.
3. If the user asks to log an expense, fuel, trip update, or payment, or uploads a bill image, return a JSON object with:
   - "reply": natural-language response in the user's language
   - "proposedAction": null OR { "actionType": "ADD_FUEL" | "ADD_EXPENSE" | "ADD_INCOME" | "UPDATE_TRIP", "summary": "...", "fields": { ... } }
   The Android app will ALWAYS show a confirmation screen before saving any record.
Respond strictly in valid JSON with keys "reply" and "proposedAction".`;

async function callGemini(prompt: string, imageBase64?: string, imageMimeType?: string): Promise<string> {
  const apiKey = Deno.env.get("GEMINI_API_KEY");
  if (!apiKey) throw new Error("GEMINI_API_KEY not configured");
  const model = Deno.env.get("GEMINI_MODEL") || "gemini-2.5-flash";

  const parts: Array<Record<string, unknown>> = [{ text: prompt }];
  if (imageBase64 && imageMimeType) {
    parts.push({ inline_data: { mime_type: imageMimeType, data: imageBase64 } });
  }

  const res = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${apiKey}`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        systemInstruction: { parts: [{ text: SYSTEM_PROMPT }] },
        contents: [{ role: "user", parts }],
        generationConfig: { responseMimeType: "application/json", temperature: 0.2 },
      }),
    },
  );

  if (res.status === 429) {
    throw new Error("QUOTA_EXHAUSTED");
  }
  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Gemini error ${res.status}: ${errText}`);
  }
  const data = await res.json();
  return data?.candidates?.[0]?.content?.parts?.[0]?.text ?? '{"reply":"Sorry, no response generated.","proposedAction":null}';
}

async function callNvidiaTranslate(text: string, langPair: string): Promise<string> {
  const apiKey = Deno.env.get("NVIDIA_TRANSLATE_API_KEY");
  if (!apiKey) throw new Error("NVIDIA_TRANSLATE_API_KEY not configured");
  const res = await fetch("https://integrate.api.nvidia.com/v1/chat/completions", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${apiKey}`,
    },
    body: JSON.stringify({
      model: "nvidia/riva-translate-4b-instruct-v2",
      messages: [
        { role: "system", content: langPair },
        { role: "user", content: text },
      ],
      temperature: 0,
      top_p: 0.9,
      max_tokens: 512,
      stream: false,
    }),
  });
  if (!res.ok) throw new Error(`NVIDIA Translate error ${res.status}`);
  const data = await res.json();
  const translated = data?.choices?.[0]?.message?.content ?? text;
  return JSON.stringify({ reply: translated, proposedAction: null });
}

async function callGroq(prompt: string): Promise<string> {
  const apiKey = Deno.env.get("GROQ_API_KEY");
  if (!apiKey) throw new Error("GROQ_API_KEY not configured");
  const model = Deno.env.get("GROQ_MODEL") || "llama-3.3-70b-versatile";

  const res = await fetch("https://api.groq.com/openai/v1/chat/completions", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${apiKey}`,
    },
    body: JSON.stringify({
      model,
      response_format: { type: "json_object" },
      temperature: 0.2,
      messages: [
        { role: "system", content: SYSTEM_PROMPT },
        { role: "user", content: prompt },
      ],
    }),
  });

  if (res.status === 429) {
    throw new Error("QUOTA_EXHAUSTED");
  }
  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Groq error ${res.status}: ${errText}`);
  }
  const data = await res.json();
  return data?.choices?.[0]?.message?.content ?? '{"reply":"Sorry, no response generated.","proposedAction":null}';
}

serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Missing Authorization header" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY")!;
    const supabase = createClient(supabaseUrl, supabaseAnonKey, {
      global: { headers: { Authorization: authHeader } },
    });

    const { data: { user }, error: userErr } = await supabase.auth.getUser();
    if (userErr || !user) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body: AiRequestBody = await req.json();
    const { data: profile } = await supabase
      .from("profiles")
      .select("role, organization_id, full_name, preferred_language")
      .eq("id", user.id)
      .single();

    // RLS automatically scopes queries to what this user is allowed to see
    const [{ data: recentTrips }, { data: recentCashbook }, { data: recentFuel }] = await Promise.all([
      supabase.from("trips").select("trip_date,pickup_location,destination,freight_amount,advance_payment,remaining_payment,status,total_km").order("trip_date", { ascending: false }).limit(15),
      supabase.from("cashbook_entries").select("entry_date,entry_type,category,amount,payment_method").order("entry_date", { ascending: false }).limit(30),
      supabase.from("fuel_logs").select("fuel_date,litres,total_amount,odometer_reading,is_full_tank").order("fuel_date", { ascending: false }).limit(10),
    ]);

    const verifiedContext = {
      userRole: profile?.role ?? "DRIVER",
      language: body.language ?? profile?.preferred_language ?? "hinglish",
      recentTrips: recentTrips ?? [],
      recentCashbook: recentCashbook ?? [],
      recentFuel: recentFuel ?? [],
      offlineClientSummary: body.localContextSummary ?? {},
    };

    const fullPrompt = `VERIFIED_BUSINESS_CONTEXT:\n${JSON.stringify(verifiedContext)}\n\nUSER_MESSAGE (${verifiedContext.language}):\n${body.message}`;
    const provider = (Deno.env.get("AI_PROVIDER") || "gemini").toLowerCase();

    let rawJson: string;
    try {
      if (body.action === "translate" && body.targetLang) {
        rawJson = await callNvidiaTranslate(body.message, body.targetLang);
      } else {
        rawJson = provider === "groq"
          ? await callGroq(fullPrompt)
          : await callGemini(fullPrompt, body.imageBase64, body.imageMimeType);
      }
    } catch (e) {
      if (e instanceof Error && e.message === "QUOTA_EXHAUSTED") {
        return new Response(
          JSON.stringify({
            reply: "AI service free quota is temporarily exhausted. Please try again later or enter the record manually.",
            proposedAction: null,
            quotaExhausted: true,
          }),
          { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } },
        );
      }
      throw e;
    }

    return new Response(rawJson, {
      status: 200,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(
      JSON.stringify({
        reply: "Unable to process AI request right now. Please check connection or try manual entry.",
        proposedAction: null,
        error: err instanceof Error ? err.message : "Unknown error",
      }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
