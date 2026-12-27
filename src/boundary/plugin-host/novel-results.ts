import { catch as withFallback, z } from "zod";

// accept numbers and booleans because Kotlin reads both as strings.
const textScalarSchema = z.union([z.string(), z.number(), z.boolean()]);
const optionalTextSchema = textScalarSchema.nullish();
const optionalNumberSchema = z
  .union([z.number(), z.string()])
  .nullish();
const extraFieldSchema = z.json();
export const titleKindSchema = z.enum(["novel", "comic"]);

const novelLinkSchema = z
  .object({
    name: textScalarSchema,
    path: textScalarSchema,
    cover: optionalTextSchema,
  })
  .catchall(extraFieldSchema);
const chapterLinkSchema = z
  .object({
    name: textScalarSchema,
    path: textScalarSchema,
    releaseTime: optionalTextSchema,
    chapterNumber: optionalNumberSchema,
    page: optionalTextSchema,
  })
  .catchall(extraFieldSchema);

export const novelLinksSchema = z.array(novelLinkSchema);
export const sourceNovelSchema = novelLinkSchema.extend({
  author: optionalTextSchema,
  artist: optionalTextSchema,
  status: optionalTextSchema,
  summary: optionalTextSchema,
  genres: optionalTextSchema,
  chapters: z.array(chapterLinkSchema).nullish(),
  totalPages: optionalNumberSchema,
  rating: optionalNumberSchema,
  kind: withFallback(titleKindSchema.optional(), undefined),
});
