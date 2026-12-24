import * as z from "zod";


export const NovelStatusSchema = z.enum([
    "ongoing",
    "completed",
    "paused",
    "unknown",
]);
export type NovelStatus = z.infer<typeof NovelStatusSchema>;

export const ChapterSchema = z.object({
    "path": z.string(),
    "read": z.boolean(),
    "title": z.string(),
});
export type Chapter = z.infer<typeof ChapterSchema>;

export const NovelSchema = z.object({
    "author": z.string().optional(),
    "chapters": z.array(ChapterSchema),
    "path": z.string(),
    "sourceId": z.string(),
    "status": NovelStatusSchema,
    "title": z.string(),
});
export type Novel = z.infer<typeof NovelSchema>;
