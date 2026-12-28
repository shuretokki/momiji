import { catch as withFallback, z } from "zod";
import type {
  ChapterLink,
  NovelLink,
  SourceNovel,
  TitleKind,
} from "#sdk/plugin.ts";

// zod catchall inputs require index signatures on result objects.
type JsonFields<T> = { [K in keyof T]: JsonFields<T[K]> };
export type CheckedInputSchema<Result, Schema extends z.ZodType> =
  JsonFields<Result> extends z.input<Schema> ? Schema : never;

// catchalls let input type checks accept fields outside schema shapes.
export type CheckedResultSchema<Result, Schema extends z.ZodObject> = [
  keyof Result,
] extends [keyof Schema["shape"]]
  ? [keyof Schema["shape"]] extends [keyof Result]
    ? CheckedInputSchema<Result, Schema>
    : never
  : never;

// accept numbers and booleans because Kotlin reads both as strings.
const textScalarSchema = z.union([z.string(), z.number(), z.boolean()]);
const optionalTextSchema = textScalarSchema.nullish();
const optionalNumberSchema = z
  .union([z.number(), z.string()])
  .nullish();
const extraFieldSchema = z.json();
const titleKinds = z.enum(["novel", "comic"]);
export const titleKindSchema = titleKinds satisfies CheckedInputSchema<
  TitleKind,
  typeof titleKinds
>;

const novelLink = z
  .object({
    name: textScalarSchema,
    path: textScalarSchema,
    cover: optionalTextSchema,
    kind: withFallback(titleKindSchema.optional(), undefined),
  })
  .catchall(extraFieldSchema);
const chapterLink = z
  .object({
    name: textScalarSchema,
    path: textScalarSchema,
    releaseTime: optionalTextSchema,
    chapterNumber: optionalNumberSchema,
    page: optionalTextSchema,
  })
  .catchall(extraFieldSchema);

const novelLinkSchema = novelLink satisfies CheckedResultSchema<
  NovelLink,
  typeof novelLink
>;
const chapterLinkSchema = chapterLink satisfies CheckedResultSchema<
  ChapterLink,
  typeof chapterLink
>;
const novelLinks = z.array(novelLinkSchema);
export const novelLinksSchema = novelLinks satisfies CheckedInputSchema<
  Array<NovelLink>,
  typeof novelLinks
>;
const sourceNovel = novelLinkSchema.extend({
  author: optionalTextSchema,
  artist: optionalTextSchema,
  status: optionalTextSchema,
  summary: optionalTextSchema,
  genres: optionalTextSchema,
  chapters: z.array(chapterLinkSchema).nullish(),
  totalPages: optionalNumberSchema,
  rating: optionalNumberSchema,
});
export const sourceNovelSchema =
  sourceNovel satisfies CheckedResultSchema<
    SourceNovel,
    typeof sourceNovel
  >;
