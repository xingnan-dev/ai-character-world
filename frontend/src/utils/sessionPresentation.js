const text = value => typeof value === 'string' ? value.trim() : ''

export function sessionTitle(session) {
  return text(session?.title) || text(session?.characterName) || text(session?.avatarName) || '对话'
}

export function sessionCharacterName(session) {
  return text(session?.characterName) || text(session?.avatarName) || sessionTitle(session)
}

export function sessionSummary(session) {
  return text(session?.identity) || text(session?.corePersonality) || `与 ${sessionCharacterName(session)} 的对话`
}

export function latestSession(sessions) {
  return Array.isArray(sessions) && sessions.length ? sessions[0] : null
}

export function sessionForCharacter(sessions, characterId) {
  if (!Array.isArray(sessions) || characterId == null) return null
  return sessions.find(session => String(session?.characterId) === String(characterId)) || null
}

export function formatSessionStamp(value, now = new Date()) {
  const raw = text(value)
  if (!raw) return ''
  const date = new Date(raw)
  if (Number.isNaN(date.getTime())) return raw
  const sameYear = date.getFullYear() === now.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return sameYear ? `${month}-${day} ${hours}:${minutes}` : `${date.getFullYear()}-${month}-${day}`
}

export function compactSnippet(value, limit = 46) {
  const normalized = text(value).replace(/\s+/g, ' ')
  if (!normalized) return ''
  return Array.from(normalized).length > limit
    ? `${Array.from(normalized).slice(0, limit).join('')}…`
    : normalized
}

export function latestMessageSummary(messages) {
  const list = Array.isArray(messages) ? messages : []
  for (let index = list.length - 1; index >= 0; index -= 1) {
    const content = compactSnippet(list[index]?.content)
    if (!content) continue
    return {
      content,
      role: text(list[index]?.role),
      time: text(list[index]?.createTime)
    }
  }
  return { content: '', role: '', time: '' }
}
