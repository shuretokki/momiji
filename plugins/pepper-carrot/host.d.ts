declare module "@libs/fetch" {
  import type { fetchApi as hostFetchApi } from "#src/boundary/plugin-host/fetch.ts";

  export const fetchApi: typeof hostFetchApi;
}
