declare module "@libs/fetch" {
  import type { fetchApi as hostFetchApi } from "#host/fetch.ts";

  export const fetchApi: typeof hostFetchApi;
}
