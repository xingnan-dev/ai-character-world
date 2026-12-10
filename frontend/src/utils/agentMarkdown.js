import { marked } from 'marked'
import createDOMPurify from 'dompurify'

// Final natural-language results only. Tool arguments, observations and stored JSON
// stay in the structured payload view.
const ALLOWED_TAGS = [
  'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'p', 'br', 'hr',
  'ul', 'ol', 'li',
  'strong', 'b', 'em', 'i', 'del',
  'code', 'pre', 'blockquote',
  'a',
  'table', 'thead', 'tbody', 'tr', 'th', 'td'
]
const ALLOWED_ATTR = ['href', 'title']
// Only explicit web/mail links and same-origin relative links. No javascript:, data:,
// file:, or protocol-relative URLs.
const SAFE_URI = /^(?:(?:https?|mailto):|\/(?!\/))/i

let purifier = null

const browserWindow = () => {
  if (typeof window !== 'undefined' && window?.document) return window
  if (globalThis.window?.document) return globalThis.window
  return null
}

const getPurifier = () => {
  if (purifier) return purifier
  const scope = browserWindow()
  if (!scope) return null
  purifier = typeof createDOMPurify.sanitize === 'function'
    ? createDOMPurify
    : createDOMPurify(scope)
  return purifier
}

const sanitize = html => {
  const instance = getPurifier()
  // Fail closed if the browser DOM is unavailable.
  if (!instance) return ''
  return instance.sanitize(html, {
    ALLOWED_TAGS,
    ALLOWED_ATTR,
    ALLOWED_URI_REGEXP: SAFE_URI,
    KEEP_CONTENT: true,
    FORBID_ATTR: ['style', 'src', 'srcset', 'onerror', 'onload']
  })
}

/**
 * Render already-trusted final natural-language text as sanitized Markdown.
 * Structured JSON must use the raw payload component instead.
 */
export const renderAgentMarkdown = value => {
  const source = value == null ? '' : String(value)
  if (!source.trim()) return { html: '', empty: true }
  const rendered = marked.parse(source, { gfm: true, breaks: true })
  return { html: sanitize(String(rendered)), empty: false }
}
