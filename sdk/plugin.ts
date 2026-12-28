/** Export this contract as your plugin's default export. */
export interface Plugin {
  /** Keep this source identifier stable across releases. */
  id: string;
  /** Show this source name to readers. */
  name: string;
  /** Supply a base URL for relative links from this source. */
  site: string;
  /** Identify this source's language with a language code. */
  lang: string;
  /** Identify this plugin release. */
  version: string;
  /** Describe account support, reading behavior, and title format. */
  momiji?: PluginDetails;
  /** Define browse controls by key. Omit to offer no filters. */
  filters?: Record<string, Filter>;
  /** Define settings by storage key. Omit to offer no settings. */
  pluginSettings?: Record<string, Setting>;
  /** Set picture request headers. Omit to send no plugin headers. */
  imageRequestInit?: ImageRequestInit;

  /**
   * List popular or latest titles.
   *
   * @param page - Page number starting at one.
   * @param options - Browse order and filter choices.
   * @returns Links for this page, or an empty array if there are none.
   */
  popularNovels(
    page: number,
    options: BrowseOptions,
  ): Promise<Array<NovelLink>>;

  /**
   * Find titles that match a reader's search text.
   *
   * @param term - Search text supplied by a reader.
   * @param page - Page number starting at one.
   * @returns Links for this page, or an empty array if none match.
   */
  searchNovels(term: string, page: number): Promise<Array<NovelLink>>;

  /**
   * Load title details and initial chapter links.
   *
   * @param path - Title identifier from a browse or search result.
   * @returns Title details and any initial chapter links.
   */
  parseNovel(path: string): Promise<SourceNovel>;

  /**
   * Load another page of chapter links.
   *
   * If all chapters fit on one page, omit this method.
   *
   * @param path - Title identifier from a browse or search result.
   * @param page - Chapter list page identifier supplied as text.
   * @returns Chapter links for this page.
   */
  parsePage?(path: string, page: string): Promise<ChapterPage>;

  /**
   * Return HTML or picture addresses in reading order.
   *
   * @param path - Chapter identifier from a chapter link.
   * @returns HTML or pictures in reading order.
   */
  parseChapter(path: string): Promise<Chapter>;
}

interface BrowseOptions {
  /** Choose latest titles when true, or popular titles when false. */
  showLatestNovels: boolean;
  /** Use reader choices or plugin defaults when available. */
  filters: FilterValues | undefined;
}

interface ImageRequestInit {
  /** Supply up to 20 headers with text names and values. */
  headers: Record<string, string>;
}

/** Identify a title in browse and search results. */
export interface NovelLink {
  /** Show this title in browse and search results. */
  name: string;
  /** Pass this source identifier to {@link Plugin.parseNovel}. */
  path: string;
  /** Set a cover address. Omit to show a title in place of a cover. */
  cover?: string;
  /** Omit to use a saved kind or a plugin default, if available. */
  kind?: TitleKind;
}

/** Return title details and chapter links for its first page. */
export interface SourceNovel extends NovelLink {
  /** Credit a writer. If unknown, omit this field. */
  author?: string;
  /** Credit an artist. If unknown, omit this field. */
  artist?: string;
  /** Give a publication status from `@libs/novelStatus`, if known. */
  status?: string;
  /** Describe this title. If unavailable, omit this field. */
  summary?: string;
  /** Separate genre names with commas. If unknown, omit this field. */
  genres?: string;
  /** List first page of chapters. If none exist, use an empty array. */
  chapters: Array<ChapterLink>;
  /** Count pages of chapter links. For one page, omit this field. */
  totalPages?: number;
  /** Rate this title from zero to five points. Omit if unknown. */
  rating?: number;
}

/** Identify one chapter in a title's chapter list. */
export interface ChapterLink {
  /** Show this chapter title in a chapter list. */
  name: string;
  /** Pass this source identifier to {@link Plugin.parseChapter}. */
  path: string;
  /** Give a timestamp with UTC offset or text. Omit if unknown. */
  releaseTime?: string;
  /** Give a chapter number, including fractions. Omit if unknown. */
  chapterNumber?: number;
  /** @deprecated Older plugins set this field. Momiji ignores it. */
  page?: string;
}

/** Return links for a page requested by {@link Plugin.parsePage}. */
export interface ChapterPage {
  /** List links for this page. If none exist, return an empty array. */
  chapters: Array<ChapterLink>;
}

/** Return HTML for text chapters or addresses for picture chapters. */
export type Chapter = string | ChapterPictures;

interface ChapterPictures {
  /** Supply at least one picture address in reading order. */
  pages: Array<string>;
}

/** Choose which reader Momiji opens for a title. */
export type TitleKind = "novel" | "comic";

/** Control sign-in, chapter prefetch, and reader defaults. */
export interface PluginDetails {
  /** Set false to hide sign-in. Omit if account support is unknown. */
  hasAccounts?: boolean;
  /**
   * Set true if opening a chapter marks that chapter read on this site.
   *
   * If this behavior is unknown, omit this field.
   * Momiji prefetches for signed-in readers only when false.
   */
  openingMarksRead?: boolean;
  /** Set a fallback format for titles that omit their own format. */
  kind?: TitleKind;
}

/** Define a browse control with a choice to use before reader input. */
export type Filter =
  | TextControl
  | PickerFilter
  | CheckboxFilter
  | SwitchControl
  | ExcludableCheckboxFilter
  | MultiTextFilter;

/** Read browse choices by filter key, with only a type and value. */
export type FilterValues = Record<
  string,
  {
    [K in Filter["type"]]: Pick<
      Extract<Filter, { type: K }>,
      "type" | "value"
    >;
  }[Filter["type"]]
>;

/** Associate a displayed label with a value sent to your plugin. */
interface Choice {
  label: string;
  /** Send this identifier when a reader selects this choice. */
  value: string;
}

interface Control {
  label: string;
}

interface TextControl extends Control {
  type: "Text";
  /** Supply text to show before reader input. */
  value: string;
}

interface PickerFilter extends Control {
  type: "Picker";
  /** Set a default using a choice identifier. */
  value: string;
  options: Array<Choice>;
}

interface CheckboxFilter extends Control {
  type: "Checkbox";
  /** Check choices by identifier before a reader makes changes. */
  value: Array<string>;
  options: Array<Choice>;
}

interface SwitchControl extends Control {
  type: "Switch";
  /** Turn this switch on by default when true. */
  value: boolean;
}

/** Give each choice a matching and an excluding state. */
interface ExcludableCheckboxFilter extends Control {
  type: "XCheckbox";
  /** Set choices to include or exclude before reader input. */
  value: CheckboxSelection;
  options: Array<Choice>;
}

interface CheckboxSelection {
  /** Include choices by identifier. Omit to include no choices. */
  include?: Array<string>;
  /** Exclude choices by identifier. Omit to exclude no choices. */
  exclude?: Array<string>;
}

/** Accept several text entries in one browse filter. */
interface MultiTextFilter extends Control {
  type: "MultiText";
  /** Supply text entries to show before reader input. */
  value: Array<string>;
}

/** Define a control with a default when no saved value exists. */
export type Setting = TextSetting | SelectSetting | SwitchControl;

interface TextSetting extends Omit<TextControl, "type"> {
  /** Omit this field to use a text input by default. */
  type?: "Text";
}

interface SelectSetting extends Control {
  type: "Select";
  /** Set a default using a choice identifier. */
  value: string;
  options: Array<Choice>;
}
