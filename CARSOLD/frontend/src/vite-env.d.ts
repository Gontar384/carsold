/// <reference types="vite/client" />

import {ModuleRunnerImportMeta} from "vite/module-runner";

interface ImportMetaEnv extends ModuleRunnerImportMeta{
    readonly VITE_BACKEND_URL: string;
    readonly VITE_MAPS_APIKEY: string;
    readonly VITE_UMAMI_SRC?: string;
    readonly VITE_UMAMI_WEBSITE_ID?: string;
}

interface ImportMeta {
    readonly env: ImportMetaEnv;
}