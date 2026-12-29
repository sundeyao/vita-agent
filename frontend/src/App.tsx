import { useState } from 'react'
import { Activity, ChevronDown, PanelRight, UserRound, ClipboardList } from 'lucide-react'
import { StatePanel } from './components/StatePanel'
import { TraceDrawer } from './components/TraceDrawer'
import { ChatPane } from './components/ChatPane'
import type { AgentEvent, Identity } from './types/agent'

const users: Identity[] = [
  { id: 1001, role: 'USER', label: '普通用户 林晓 #1001' },
  { id: 9001, role: 'HEALTH_MANAGER', label: '健康管理师 #9001' },
  { id: 1002, role: 'USER', label: '对照用户 陈明 #1002' },
]

export default function App() {
  const [user, setUser] = useState(users[0])
  const [events, setEvents] = useState<AgentEvent[]>([])
  const [trace, setTrace] = useState(() => window.innerWidth >= 1100)
  const [profile, setProfile] = useState(false)
  const [status, setStatus] = useState('等待请求')
  const [healthVersion, setHealthVersion] = useState(0)
  const refreshHealthState = () => setHealthVersion(v => v + 1)

  function reset(next = '等待请求') {
    setStatus(next)
    setEvents([])
  }

  return <>
    <header className="topbar">
      <div className="brand"><i><Activity strokeWidth={2.6} /></i>VitaAgent</div>
      <span className="tagline">个人健康助手</span>
      <div className="ml-auto flex items-center gap-3">
        <button className="show-profile icon-btn" aria-label="查看健康档案" onClick={() => setProfile(true)}><ClipboardList /></button>
        <label className="switcher">
          <UserRound size={16} />
          <select aria-label="切换角色" value={user.id} onChange={e => {
            setUser(users.find(u => u.id === Number(e.target.value))!)
            reset()
          }}>
            {users.map(u => <option key={u.id} value={u.id}>{u.label}</option>)}
          </select>
          <ChevronDown size={15} />
        </label>
        <button className={'toggle ' + (trace ? 'active' : '')} aria-pressed={trace}
          aria-label="切换执行轨迹" onClick={() => setTrace(!trace)}><PanelRight size={17} /><span>Trace</span></button>
      </div>
    </header>
    <main>
      {profile && <button className="scrim profile-mask" aria-label="关闭健康档案" onClick={() => setProfile(false)} />}
      <StatePanel key={'state' + user.id} user={user} open={profile} close={() => setProfile(false)}
        healthVersion={healthVersion} />
      <ChatPane key={user.id} user={user} reset={reset} status={setStatus} refreshHealthState={refreshHealthState}
        onEvent={event => setEvents(prev => [...prev, event])} />
      {trace && <>
        <button className="scrim trace-mask" aria-label="收起轨迹" onClick={() => setTrace(false)} />
        <TraceDrawer events={events} status={status} close={() => setTrace(false)} />
      </>}
    </main>
  </>
}
