import { fetchApi } from "@libs/fetch";
import { load } from "cheerio";
import type { Plugin } from "#src/boundary/plugin-host/host.ts";

const SITE = "https://www.peppercarrot.com";
const NOVEL_PATH = "/en/webcomics/peppercarrot.html";
const COMIC = {
  name: "Pepper&Carrot",
  path: NOVEL_PATH,
  cover:
    `${SITE}/0_sources/ep01_Potion-of-Flight/low-res/` +
    "en_Pepper-and-Carrot_by-David-Revoy_E01P00.jpg",
};
const SUMMARY =
  "Based on Pepper&Carrot by David Revoy, licensed under Creative " +
  "Commons Attribution 4.0 International (CC BY 4.0).\n" +
  `${SITE}\nhttps://creativecommons.org/licenses/by/4.0/\n` +
  `Episode credits: ${SITE}/en/about/index.html#credits`;
const EPISODE_PATH_PATTERN = /^\/en\/webcomic\/(ep(\d+)_[\w-]+)\.html$/u;
const PAGE_FILENAME_PATTERN =
  /^(?:gfx-only\/)?(?:en|gfx)_[\w.-]+\.(?:jpe?g|png|gif|webp)$/iu;
const EPISODE_LIST_ERROR = "Pepper&Carrot episode list format changed.";

function sitePath(url: string): string {
  return url.startsWith(SITE) ? url.slice(SITE.length) : url;
}

async function readPage(path: string) {
  const res = await fetchApi(`${SITE}${path}`);
  if (!res.ok) {
    throw new Error(`Pepper&Carrot returned HTTP ${res.status}.`);
  }
  return load(await res.text());
}

async function parseNovel(path: string) {
  if (sitePath(path) !== NOVEL_PATH) {
    throw new Error("Unknown Pepper&Carrot comic address.");
  }
  const $ = await readPage(NOVEL_PATH);
  const cards = $("figure.thumbnail").toArray();
  if (cards.length === 0) {
    throw new Error(EPISODE_LIST_ERROR);
  }
  const seen = new Set<number>();
  const chapters = cards.map((card) => {
    const link = $(card).find("figcaption > a").first();
    const name = link.text().trim();
    const path = sitePath(link.attr("href") ?? "");
    const n = Number(EPISODE_PATH_PATTERN.exec(path)?.[2]);
    if (name === "" || !Number.isSafeInteger(n) || seen.has(n)) {
      throw new Error(EPISODE_LIST_ERROR);
    }
    seen.add(n);
    return { name, path, chapterNumber: n };
  });
  chapters.sort((a, b) => a.chapterNumber - b.chapterNumber);
  return { ...COMIC, author: "David Revoy", summary: SUMMARY, chapters };
}

async function parseChapter(path: string) {
  const page = sitePath(path);
  const dir = EPISODE_PATH_PATTERN.exec(page)?.[1];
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
      !PAGE_FILENAME_PATTERN.test(path.slice(base.length))
    ) {
      throw new Error(msg);
    }
    return `${SITE}${path}`;
  });
  return { pages };
}

const plugin = {
  id: "pepper-carrot",
  name: COMIC.name,
  site: SITE,
  lang: "en",
  version: "1.0.0",
  sonnet: { hasAccounts: false, kind: "comic" },
  popularNovels: (page: number) =>
    Promise.resolve(page === 1 ? [COMIC] : []),
  searchNovels: (term: string, page: number) => {
    const query = term.toLowerCase().replaceAll(/[\s&-]/gu, "");
    return Promise.resolve(
      page === 1 && "peppercarrot".includes(query) ? [COMIC] : [],
    );
  },
  parseNovel,
  parseChapter,
};

export default plugin satisfies Plugin;
