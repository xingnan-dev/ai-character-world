export function createChatStreamSyncGate() {
  const latestTokens = new Map()

  return {
    begin(sessionId) {
      const token = (latestTokens.get(sessionId) || 0) + 1
      latestTokens.set(sessionId, token)
      return token
    },
    isCurrent(sessionId, token) {
      return latestTokens.get(sessionId) === token
    }
  }
}
