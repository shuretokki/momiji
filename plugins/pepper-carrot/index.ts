import { fetchApi } from "@libs/fetch";
import { load } from "cheerio";
import type { Plugin } from "#src/boundary/plugin-host/host.ts";

const site = "https://www.peppercarrot.com";
const novelPath = "/en/webcomics/peppercarrot.html";
const comic = {
  name: "Pepper&Carrot",
  path: novelPath,
  cover:
    `${site}/0_sources/ep01_Potion-of-Flight/low-res/` +
    "en_Pepper-and-Carrot_by-David-Revoy_E01P00.jpg",
};
const plugin = {
  id: "pepper-carrot",
  name: comic.name,
  site,
  lang: "en",
  version: "1.0.0",
  sonnet: { hasAccounts: false, kind: "comic" },
  popularNovels: (page: number) =>
    Promise.resolve(page === 1 ? [comic] : []),
  searchNovels: (term: string, page: number) => {
    const query = term.toLowerCase().replaceAll(/[\s&-]/gu, "");
    return Promise.resolve(
      page === 1 && "peppercarrot".includes(query) ? [comic] : [],
    );
  },
  parseNovel,
  parseChapter,
};

const comicSummary =
  "Based on Pepper&Carrot by David Revoy, licensed under Creative " +
  "Commons Attribution 4.0 International (CC BY 4.0).\n" +
  `${site}\nhttps://creativecommons.org/licenses/by/4.0/\n` +
  `Episode credits: ${site}/en/about/index.html#credits`;
const episodePathPattern = /^\/en\/webcomic\/(ep(\d+)_[\w-]+)\.html$/u;
const episodeListError = "Pepper&Carrot episode list format changed.";

async function parseNovel(path: string) {
  if (sitePath(path) !== novelPath) {
    throw new Error("Unknown Pepper&Carrot comic address.");
  }
  const $ = await readPage(novelPath);
  const cards = $("figure.thumbnail").toArray();
  if (cards.length === 0) {
    throw new Error(episodeListError);
  }
  const seen = new Set<number>();
  const chapters = cards.map((card) => {
    const link = $(card).find("figcaption > a").first();
    const name = link.text().trim();
    const path = sitePath(link.attr("href") ?? "");
    const n = Number(episodePathPattern.exec(path)?.[2]);
    if (name === "" || !Number.isSafeInteger(n) || seen.has(n)) {
      throw new Error(episodeListError);
    }
    seen.add(n);
    return { name, path, chapterNumber: n };
  });
  chapters.sort((a, b) => a.chapterNumber - b.chapterNumber);
  return {
    ...comic,
    author: "David Revoy",
    summary: comicSummary,
    chapters,
  };
}

const pageFilenamePattern =
  /^(?:gfx-only\/)?(?:en|gfx)_[\w.-]+\.(?:jpe?g|png|gif|webp)$/iu;

async function parseChapter(path: string) {
  const page = sitePath(path);
  const dir = episodePathPattern.exec(page)?.[1];
  if (dir === undefined) {
    throw new Error("Unknown Pepper&Carrot episode address.");
  }
  const $ = await readPage(page);
  const base = `/0_sources/${dir}/low-res/`;
  const imgs = $(".webcomic-page > img").toArray();
  const msg = "Pepper&Carrot episode picture format changed.";
  if (imgs.length === 0) {
    throw new Error(msg);
  }
  const pages = imgs.map((img) => {
    const path = sitePath($(img).attr("src") ?? "");
    if (
      !path.startsWith(base) ||
      !pageFilenamePattern.test(path.slice(base.length))
    ) {
      throw new Error(msg);
    }
    return `${site}${path}`;
  });
  return { pages };
}

function sitePath(url: string): string {
  return url.startsWith(site) ? url.slice(site.length) : url;
}

async function readPage(path: string) {
  const res = await fetchApi(`${site}${path}`);
  if (!res.ok) {
    throw new Error(`Pepper&Carrot returned HTTP ${res.status}.`);
  }
  return load(await res.text());
}

export default plugin satisfies Plugin;
