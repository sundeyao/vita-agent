import { Braces, Check, CircleCheck, Cpu, GitBranch, MessageSquareText, PanelRightClose, ShieldCheck, ShieldAlert, TriangleAlert, Wrench } from 'lucide-react'
import type { AgentEvent } from '../types/agent'

function step(event: AgentEvent) {
  const { type, payload, node } = event
  switch (type) {
    case 'guardrail': return { icon: payload.blocked ? ShieldAlert : ShieldCheck,
      title: (node === 'PrivacyGuardrail' ? '隐私检查' : '安全检查') + (payload.blocked ? ' · 已拦截' : ' · 通过') }
    case 'tool_call': return { icon: Wrench, title: '调用工具', json: payload.arguments }
    case 'tool_result': return { icon: Braces, title: '工具返回', json: payload.result }
    case 'thought': return { icon: Cpu, title: payload.message }
    case 'token': return { icon: MessageSquareText, title: '开始输出' }
    case 'done': return { icon: CircleCheck, title: '请求完成' }
    case 'error': return { icon: TriangleAlert, title: '请求失败' }
    default: return { icon: Check, title: type }
  }
}

export function TraceDrawer({ events, status, close }: { events: AgentEvent[]; status: string; close: () => void }) {
  const calls = events.reduce((n, e) => e.payload.llmCalls ?? n, 0)
  const blocked = events.some(e => e.payload.blocked)
  const metadata = events.reduce<AgentEvent['payload']>((last, e) =>
    e.payload.promptVersion ? e.payload : last, {})
  return <aside className="panel trace">
    <div className="panel-title"><GitBranch />执行轨迹
      <button className="icon-btn ml-auto" onClick={close} aria-label="收起 Trace"><PanelRightClose /></button>
    </div>
    <section>
      <div className="flex items-center justify-between gap-2">
        <span className="flex items-center gap-2 text-xs text-slate-500"><i className={'dot ' + (events.length ? 'live' : '')} />{status}</span>
        <b className={'calls ' + (blocked ? 'blocked' : '')}><Cpu size={14} />LLM Calls: {calls}</b>
      </div>
      <div className="trace-id">Trace ID <code>{events[0]?.traceId ?? '—'}</code></div>
      {metadata.promptVersion && <div className="mt-2 flex flex-wrap gap-1.5 text-xs">
        <span className="rounded bg-teal-50 px-2 py-1 text-teal-800 break-all" title="模型">
          {metadata.modelName ?? '未调用模型'}
        </span>
        <span className="rounded bg-slate-100 px-2 py-1 text-slate-600 break-all" title="提示词版本">
          {metadata.promptVersion}
        </span>
      </div>}
    </section>
    <section>
      <h3>节点时间轴</h3>
      {!events.length && <div className="waiting">
        <div className="path-art"><ShieldCheck /><span /><Cpu /><span /><Check /></div>
        <b>等待对话开始</b>
        <p>发送消息后，在这里查看安全检查、工具调用与模型耗时。</p>
      </div>}
      <ol key={events[0]?.traceId}>
        {events.map((event, index) => {
          const { icon: Icon, title, json } = step(event)
          return <li key={index} className={event.payload.blocked || event.type === 'error' ? 'warn' : ''}>
            <i><Icon size={15}/></i>
            <div className="flex justify-between gap-2 items-center"><b>{title}</b><small>{event.durationMs} ms</small></div>
            <code>{event.node}</code>
            {json !== undefined && <details><summary>{event.type === 'tool_call' ? '入参' : '出参'} JSON</summary>
              <pre>{JSON.stringify(json, null, 2)}</pre></details>}
          </li>
        })}
      </ol>
    </section>
  </aside>
}
