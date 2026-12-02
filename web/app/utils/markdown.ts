import { h, type VNode } from 'vue'

/**
 * Markdown mínimo para as respostas do assistente: parágrafos, títulos, listas,
 * tabelas, blocos de código, negrito/itálico/código inline e links http(s).
 * Renderiza VNodes (nada de `v-html`), então HTML vindo do modelo aparece como
 * texto e não executa nada.
 */
const INLINE = /(\*\*[^*\n]+\*\*|__[^_\n]+__|`[^`\n]+`|\*[^*\n]+\*|_[^_\n]+_|\[[^\]\n]+\]\([^)\s]+\))/g
const TABLE_SEPARATOR = /^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)*\|?\s*$/

export function renderMarkdown(source: string): VNode[] {
  if (!source) return []
  const lines = source.replace(/\r\n?/g, '\n').split('\n')
  const blocks: VNode[] = []
  let index = 0

  while (index < lines.length) {
    const line = lines[index]!
    if (!line.trim()) {
      index++
      continue
    }

    if (/^\s*```/.test(line)) {
      const code: string[] = []
      index++
      while (index < lines.length && !/^\s*```/.test(lines[index]!)) {
        code.push(lines[index]!)
        index++
      }
      if (index < lines.length) index++
      blocks.push(h('pre', {
        class: 'my-2 overflow-x-auto rounded-lg bg-default/60 p-3 font-mono text-[11px] leading-relaxed'
      }, [h('code', {}, code.join('\n'))]))
      continue
    }

    const heading = /^(#{1,6})\s+(.+)$/.exec(line)
    if (heading) {
      blocks.push(h('p', { class: 'mt-3 mb-1 text-sm font-semibold text-default' }, inline(heading[2]!)))
      index++
      continue
    }

    if (/^\s*([-*_])\s*(\1\s*){2,}$/.test(line)) {
      blocks.push(h('hr', { class: 'my-3 border-default' }))
      index++
      continue
    }

    if (/^\s*>\s?/.test(line)) {
      const parts: string[] = []
      while (index < lines.length && /^\s*>\s?/.test(lines[index]!)) {
        parts.push(lines[index]!.replace(/^\s*>\s?/, ''))
        index++
      }
      blocks.push(h('blockquote', { class: 'my-2 border-l-2 border-primary/40 pl-3 text-muted' },
        inline(parts.join(' '))))
      continue
    }

    if (isTableStart(lines, index)) {
      const header = splitRow(line)
      index += 2
      const rows: string[][] = []
      while (index < lines.length && lines[index]!.includes('|') && lines[index]!.trim()) {
        rows.push(splitRow(lines[index]!))
        index++
      }
      blocks.push(table(header, rows))
      continue
    }

    if (/^\s*[-*+]\s+/.test(line)) {
      const items: VNode[] = []
      while (index < lines.length && /^\s*[-*+]\s+/.test(lines[index]!)) {
        items.push(h('li', {}, inline(lines[index]!.replace(/^\s*[-*+]\s+/, ''))))
        index++
      }
      blocks.push(h('ul', { class: 'my-2 list-disc space-y-1 pl-5' }, items))
      continue
    }

    if (/^\s*\d+[.)]\s+/.test(line)) {
      const items: VNode[] = []
      while (index < lines.length && /^\s*\d+[.)]\s+/.test(lines[index]!)) {
        items.push(h('li', {}, inline(lines[index]!.replace(/^\s*\d+[.)]\s+/, ''))))
        index++
      }
      blocks.push(h('ol', { class: 'my-2 list-decimal space-y-1 pl-5' }, items))
      continue
    }

    const parts: string[] = [line.trim()]
    index++
    while (index < lines.length) {
      const candidate = lines[index]!
      if (!candidate.trim() || isBlockStart(candidate)) break
      parts.push(candidate.trim())
      index++
    }
    blocks.push(h('p', { class: 'my-1 leading-relaxed' }, inline(parts.join(' '))))
  }

  return blocks
}

function isBlockStart(line: string) {
  return /^\s*```/.test(line)
    || /^(#{1,6})\s+/.test(line)
    || /^\s*([-*_])\s*(\1\s*){2,}$/.test(line)
    || /^\s*>\s?/.test(line)
    || /^\s*[-*+]\s+/.test(line)
    || /^\s*\d+[.)]\s+/.test(line)
    || line.trim().startsWith('|')
}

function isTableStart(lines: string[], index: number) {
  const line = lines[index]
  const next = lines[index + 1]
  return Boolean(line && next && line.includes('|') && TABLE_SEPARATOR.test(next))
}

function splitRow(row: string): string[] {
  return row.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map(cell => cell.trim())
}

function table(header: string[], rows: string[][]): VNode {
  const columns = header.length
  const cell = (tag: 'th' | 'td', value: string | undefined) => h(tag, {
    class: tag === 'th'
      ? 'border-b border-default px-2 py-1 text-left font-medium'
      : 'border-b border-default/50 px-2 py-1 align-top'
  }, inline(value ?? ''))

  return h('div', { class: 'my-2 overflow-x-auto' }, [
    h('table', { class: 'w-full border-collapse text-xs' }, [
      h('thead', {}, [h('tr', {}, header.map(value => cell('th', value)))]),
      h('tbody', {}, rows.map(row => h('tr', {}, Array.from({ length: columns }, (_, i) => cell('td', row[i])))))
    ])
  ])
}

function inline(text: string): Array<string | VNode> {
  const nodes: Array<string | VNode> = []
  let last = 0
  for (const match of text.matchAll(INLINE)) {
    const start = match.index ?? 0
    if (start > last) nodes.push(text.slice(last, start))
    nodes.push(inlineToken(match[0]))
    last = start + match[0].length
  }
  if (last < text.length) nodes.push(text.slice(last))
  return nodes
}

function inlineToken(token: string): string | VNode {
  if (token.startsWith('**') || token.startsWith('__')) {
    return h('strong', { class: 'font-semibold' }, token.slice(2, -2))
  }
  if (token.startsWith('`')) {
    return h('code', { class: 'rounded bg-default/60 px-1 py-0.5 font-mono text-[0.85em]' }, token.slice(1, -1))
  }
  if (token.startsWith('*') || token.startsWith('_')) {
    return h('em', {}, token.slice(1, -1))
  }
  if (token.startsWith('[')) {
    const link = /^\[([^\]]+)\]\(([^)]+)\)$/.exec(token)
    const url = link ? safeUrl(link[2]!) : null
    if (link && url) {
      return h('a', {
        href: url,
        target: '_blank',
        rel: 'noopener noreferrer nofollow',
        class: 'text-primary underline'
      }, inline(link[1]!))
    }
  }
  return token
}

function safeUrl(value: string): string | null {
  try {
    const url = new URL(value)
    return url.protocol === 'http:' || url.protocol === 'https:' ? value : null
  } catch {
    return null
  }
}
