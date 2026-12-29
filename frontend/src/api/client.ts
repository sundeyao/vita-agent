import type { AgentEvent, HealthState, Identity } from '../types/agent'

function headers(user: Identity) {
  return { 'X-User-Id': String(user.id), 'X-User-Role': user.role }
}

export async function getState(user: Identity, signal: AbortSignal): Promise<HealthState> {
  const response = await fetch('/api/health/state', { headers: headers(user), signal })
  if (!response.ok) throw new Error('健康档案加载失败')
  return (await response.json()).data
}

export async function chat(user: Identity, sessionId: string, message: string,
                           signal: AbortSignal, receive: (event: AgentEvent) => void) {
  const response = await fetch('/api/agent/chat/stream', {
    method: 'POST',
    headers: { ...headers(user), 'Content-Type': 'application/json', Accept: 'text/event-stream, application/json' },
    body: JSON.stringify({ sessionId, message }),
    signal,
  })
  if (!response.ok || !response.body || !response.headers.get('content-type')?.includes('text/event-stream')) {
    throw new Error('对话请求失败，请检查后端服务或输入内容。')
  }
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let pending = ''
  try {
    while (true) {
      const { value, done } = await reader.read()
      pending += decoder.decode(value, { stream: !done })
      const lines = pending.split(/\r?\n/)
      pending = done ? '' : lines.pop()!
      for (const line of lines) {
        if (!line.startsWith('data:')) continue
        const event: AgentEvent = JSON.parse(line.slice(5).trim())
        receive(event)
        if (event.type === 'done' || event.type === 'error') return
      }
      if (done) throw new Error('连接已中断，请重新发送。')
    }
  } finally {
    await reader.cancel().catch(() => {})
    reader.releaseLock()
  }
}
