// Rafto Route Optimization Edge Function (NVIDIA cuOpt NIM Proxy)
// Keeps NVIDIA_CUOPT_API_KEY strictly on the server.

import { serve } from "https://deno.land/std@0.224.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.45.0";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

const INVOKE_URL = "https://optimize.api.nvidia.com/v1/nvidia/cuopt";
const STATUS_URL_PREFIX = "https://optimize.api.nvidia.com/v1/status/";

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

    const supabase = createClient(
      Deno.env.get("SUPABASE_URL")!,
      Deno.env.get("SUPABASE_ANON_KEY")!,
      { global: { headers: { Authorization: authHeader } } },
    );
    const { data: { user }, error: userErr } = await supabase.auth.getUser();
    if (userErr || !user) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const cuoptKey = Deno.env.get("NVIDIA_CUOPT_API_KEY");
    if (!cuoptKey) {
      return new Response(JSON.stringify({ error: "NVIDIA_CUOPT_API_KEY not configured" }), {
        status: 503,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body = await req.json();
    const headers = {
      Authorization: `Bearer ${cuoptKey}`,
      Accept: "application/json",
      "Content-Type": "application/json",
    };

    let response = await fetch(INVOKE_URL, {
      method: "POST",
      headers,
      body: JSON.stringify({
        action: "cuOpt_OptimizedRouting",
        data: body.data ?? body,
        client_version: "",
      }),
    });

    // Poll NVCF-REQID while 202 Accepted (max 10 polls)
    let attempts = 0;
    while (response.status === 202 && attempts < 10) {
      const reqId = response.headers.get("NVCF-REQID");
      if (!reqId) break;
      await new Promise((r) => setTimeout(r, 1000));
      response = await fetch(`${STATUS_URL_PREFIX}${reqId}`, { headers });
      attempts++;
    }

    const resultText = await response.text();
    return new Response(resultText, {
      status: response.status,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(
      JSON.stringify({ error: err instanceof Error ? err.message : "Route optimization failed" }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } },
    );
  }
});
