import type { ComposerTranslation } from 'vue-i18n';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';

declare module '@vue/runtime-core' {
    interface ComponentCustomProperties {
        $t: ComposerTranslation;
        $route: RouteLocationNormalizedLoaded;
        $router: Router;
    }
}

export {};
