// https://nuxt.com/docs/api/configuration/nuxt-config
import { themeStyle } from './app/design-system/tokens'

const publicApiUrl = (globalThis as unknown as {
  process?: { env?: Record<string, string | undefined> }
}).process?.env?.NUXT_PUBLIC_API_URL
const appBaseURL = (globalThis as unknown as {
  process?: { env?: Record<string, string | undefined> }
}).process?.env?.NUXT_APP_BASE_URL || '/'
const ofxConverterUrl = (globalThis as unknown as {
  process?: { env?: Record<string, string | undefined> }
}).process?.env?.NUXT_PUBLIC_OFX_CONVERTER_URL || 'https://meuofx.com/'
const googleClientId = (globalThis as unknown as {
  process?: { env?: Record<string, string | undefined> }
}).process?.env?.NUXT_PUBLIC_GOOGLE_CLIENT_ID

export default defineNuxtConfig({
  modules: [
    '@nuxt/eslint',
    '@nuxt/ui',
    '@vueuse/nuxt',
    '@nuxtjs/i18n'
  ],

  ssr: false,

  app: {
    baseURL: appBaseURL,
    /*
     * O Nuxt UI injeta `#build/ui.css` (com `@import "tailwindcss"` e os utilitários)
     * depois do nosso `main.css`, o que faria os ternos padrão do framework vencem
     * nossos overrides. Por isso os tokens do design system entram aqui, no <head>:
     * as variáveis `--ui-*`/`--brand-*`/`--color-*` passam a valer na cascata.
     * A fonte vem de `app/design-system/tokens.ts` (única origem dos hex).
     */
    head: {
      style: [
        { key: 'design-tokens', innerHTML: themeStyle('light') },
        { key: 'design-tokens-dark', innerHTML: themeStyle('dark') }
      ],
      link: [
        { rel: 'icon', type: 'image/svg+xml', href: `${appBaseURL}favicon.svg` },
        { rel: 'icon', href: `${appBaseURL}favicon.ico`, sizes: '32x32' },
        { rel: 'apple-touch-icon', href: `${appBaseURL}apple-touch-icon.png` }
      ],
      htmlAttrs: { lang: 'pt-BR' }
    }
  },

  devtools: {
    enabled: true
  },

  css: ['~/assets/css/main.css'],

  runtimeConfig: {
    public: {
      apiUrl: publicApiUrl,
      ofxConverterUrl,
      googleClientId
    }
  },

  routeRules: {
    '/api/**': {
      cors: true
    }
  },

  compatibilityDate: '2024-07-11',

  eslint: {
    config: {
      stylistic: {
        commaDangle: 'never',
        braceStyle: '1tbs'
      }
    }
  },
  i18n: {
    defaultLocale: 'pt',
    locales: [
      { code: 'en', name: 'English', file: 'en.json' },
      { code: 'pt', name: 'Pt', file: 'pt.json' }
    ],
    strategy: 'no_prefix',
    detectBrowserLanguage: {
      useCookie: true,
      cookieKey: 'i18n_redirected',
      redirectOn: 'root'
    }
  }
})
