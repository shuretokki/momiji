import type * as aesModule from "@libs/aes";
import type * as defaultCoverModule from "@libs/defaultCover";
import type * as fetchModule from "@libs/fetch";
import type * as filterInputsModule from "@libs/filterInputs";
import type * as isAbsoluteUrlModule from "@libs/isAbsoluteUrl";
import type * as novelStatusModule from "@libs/novelStatus";
import type * as pluginErrorModule from "@libs/pluginError";
import type * as storageModule from "@libs/storage";
import type * as utilsModule from "@libs/utils";

/** Match each `@libs/*` name to what our SDK promises authors. */
export interface SdkModules {
  "@libs/aes": typeof aesModule;
  "@libs/defaultCover": typeof defaultCoverModule;
  "@libs/fetch": typeof fetchModule;
  "@libs/filterInputs": typeof filterInputsModule;
  "@libs/isAbsoluteUrl": typeof isAbsoluteUrlModule;
  "@libs/novelStatus": typeof novelStatusModule;
  "@libs/pluginError": typeof pluginErrorModule;
  "@libs/storage": typeof storageModule;
  "@libs/utils": typeof utilsModule;
}
