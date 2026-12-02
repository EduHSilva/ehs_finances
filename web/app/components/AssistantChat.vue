<script setup lang="ts">
const { t } = useI18n()
const { activeAccount } = useFinancialAccounts()
const { conversations, send, cancel, clear, loading, error } = useFinanceAssistant()

const open = ref(false)
const draft = ref('')
const listRef = ref<HTMLElement | null>(null)
const inputRef = ref<HTMLTextAreaElement | null>(null)

const accountId = computed(() => activeAccount.value?.id || '')
const messages = computed(() => accountId.value ? conversations.value[accountId.value] ?? [] : [])
const suggestions = computed(() => [
  t('assistantSuggestion1'),
  t('assistantSuggestion2'),
  t('assistantSuggestion3')
])

function toggle() {
  open.value = !open.value
  if (open.value) {
    nextTick(() => {
      scrollToEnd()
      inputRef.value?.focus()
    })
  }
}

function scrollToEnd() {
  const element = listRef.value
  if (element) element.scrollTop = element.scrollHeight
}

function submit(text?: string) {
  const content = (text ?? draft.value).trim()
  if (!content || !accountId.value || loading.value) return
  draft.value = ''
  void send(accountId.value, content)
}

function close() {
  cancel()
  open.value = false
}

function clearChat() {
  if (accountId.value) clear(accountId.value)
}

watch(() => [messages.value.length, messages.value.at(-1)?.content], scrollToEnd)
</script>

<template>
  <div
    v-if="activeAccount"
    class="print:hidden"
  >
    <UButton
      v-if="!open"
      icon="i-lucide-sparkles"
      size="xl"
      class="fixed right-4 bottom-4 z-40 rounded-full shadow-lg sm:right-6 sm:bottom-6"
      :aria-label="t('assistantOpen')"
      @click="toggle"
    />

    <section
      v-else
      role="dialog"
      :aria-label="t('assistantTitle')"
      class="fixed inset-x-3 bottom-3 z-50 flex h-[75dvh] flex-col overflow-hidden rounded-lg bg-default shadow-2xl ring ring-default sm:inset-x-auto sm:right-6 sm:bottom-24 sm:h-[36rem] sm:w-[26rem]"
    >
      <header class="flex items-center gap-2 border-b border-default px-4 py-3">
        <UIcon
          name="i-lucide-sparkles"
          class="size-4 shrink-0 text-primary"
        />
        <div class="min-w-0 flex-1">
          <p class="truncate text-sm font-medium text-default">
            {{ t('assistantTitle') }}
          </p>
          <p class="truncate text-[11px] text-muted">
            {{ t('assistantReadOnly') }} · {{ activeAccount.name }}
          </p>
        </div>
        <UButton
          v-if="messages.length"
          icon="i-lucide-trash-2"
          color="neutral"
          variant="ghost"
          size="xs"
          :aria-label="t('assistantClear')"
          @click="clearChat"
        />
        <UButton
          icon="i-lucide-x"
          color="neutral"
          variant="ghost"
          size="xs"
          :aria-label="t('assistantClose')"
          @click="close"
        />
      </header>

      <div
        ref="listRef"
        class="flex-1 space-y-3 overflow-y-auto px-4 py-3 text-sm"
      >
        <div
          v-if="!messages.length"
          class="space-y-3"
        >
          <p class="leading-relaxed text-muted">
            {{ t('assistantIntro') }}
          </p>
          <div class="flex flex-wrap gap-2">
            <UButton
              v-for="suggestion in suggestions"
              :key="suggestion"
              :label="suggestion"
              color="neutral"
              variant="subtle"
              size="xs"
              @click="submit(suggestion)"
            />
          </div>
        </div>

        <div
          v-for="message in messages"
          :key="message.id"
          class="flex"
          :class="message.role === 'user' ? 'justify-end' : 'justify-start'"
        >
          <div
            class="max-w-[85%] rounded-2xl px-3 py-2 leading-relaxed [&>*:first-child]:mt-0 [&>*:last-child]:mb-0"
            :class="message.role === 'user' ? 'whitespace-pre-wrap bg-primary/10 text-default' : 'bg-elevated text-default'"
          >
            <span
              v-if="!message.content && loading"
              class="inline-flex items-center gap-1 py-0.5"
            >
              <span class="size-1.5 animate-bounce rounded-full bg-muted" />
              <span class="size-1.5 animate-bounce rounded-full bg-muted [animation-delay:120ms]" />
              <span class="size-1.5 animate-bounce rounded-full bg-muted [animation-delay:240ms]" />
            </span>
            <template v-else-if="message.role === 'user'">
              {{ message.content }}
            </template>
            <AssistantMarkdown
              v-else
              :content="message.content"
            />
          </div>
        </div>
      </div>

      <p
        v-if="error"
        class="border-t border-default px-4 py-2 text-xs text-error"
      >
        {{ error }}
      </p>

      <form
        class="border-t border-default p-3"
        @submit.prevent="submit()"
      >
        <div class="flex items-end gap-2">
          <textarea
            ref="inputRef"
            v-model="draft"
            rows="1"
            maxlength="2000"
            :placeholder="t('assistantPlaceholder')"
            class="max-h-32 min-h-10 flex-1 resize-none rounded-lg bg-elevated px-3 py-2 text-sm text-default placeholder:text-muted focus:ring-2 focus:ring-primary/40 focus:outline-none"
            @keydown.enter.exact.prevent="submit()"
          />
          <UButton
            type="submit"
            icon="i-lucide-send"
            :loading="loading"
            :disabled="!draft.trim() || loading"
            :aria-label="t('assistantSend')"
          />
        </div>
        <p class="mt-2 text-[11px] leading-snug text-muted">
          {{ t('assistantDisclaimer') }}
        </p>
      </form>
    </section>
  </div>
</template>
