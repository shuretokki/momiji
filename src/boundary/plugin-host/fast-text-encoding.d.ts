declare module "fast-text-encoding" {
  /** Holds both classes only where `window` and `global` are missing. */
  const codec: Partial<
    Pick<typeof globalThis, "TextDecoder" | "TextEncoder">
  >;
  export default codec;
}
