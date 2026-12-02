<script lang="ts">
import { defineComponent } from 'vue'
import { renderMarkdown } from '~/utils/markdown'

/**
 * Renderiza o markdown do assistente sem `v-html`: o parser devolve VNodes e
 * qualquer HTML inesperado vira texto comum.
 */
export default defineComponent({
  name: 'AssistantMarkdown',
  props: {
    content: {
      type: String,
      required: true
    }
  },
  setup(props) {
    return () => renderMarkdown(props.content)
  }
})
</script>
