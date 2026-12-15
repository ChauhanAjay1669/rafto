// Ambient type declarations for local IDE TypeScript checking of Supabase Deno Edge Functions.
// Ignored by Deno runtime during deployment.

declare namespace Deno {
  namespace env {
    function get(key: string): string | undefined;
  }
}

declare module "https://deno.land/std@0.224.0/http/server.ts" {
  export function serve(
    handler: (req: Request) => Response | Promise<Response>
  ): Promise<void>;
}

declare module "https://esm.sh/@supabase/supabase-js@2.45.0" {
  export interface SupabaseClient {
    auth: {
      getUser(): Promise<{ data: { user: { id: string; email?: string } | null }; error: Error | null }>;
      admin: {
        deleteUser(uid: string): Promise<{ error: Error | null }>;
      };
    };
    from(table: string): any;
  }

  export function createClient(
    supabaseUrl: string,
    supabaseKey: string,
    options?: Record<string, unknown>
  ): SupabaseClient;
}
