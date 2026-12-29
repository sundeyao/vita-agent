export type Identity = { id: number; role: 'USER' | 'HEALTH_MANAGER'; label: string }

export interface HealthState {
  profile: {
    userId: number
    nickname: string
    age: number
    gender: string
    heightCm: number
    weightKg: number
    taboos: string
    dailyCalorieTarget: number
    dailySaltLimitG: number
  } | null
  exams: {
    id: number
    examDate: string
    indicatorName: string
    indicatorValue: number
    unit: string
    referenceRange: string
    status: 'HIGH' | 'NORMAL' | 'LOW'
  }[]
  todayCalories: number
  todaySaltG: number
  pendingApprovals: unknown[]
}

export interface AgentEvent {
  traceId: string
  type: 'guardrail' | 'thought' | 'tool_call' | 'tool_result' | 'citation' | 'hitl_pause' | 'token' | 'done' | 'error'
  node: string
  payload: {
    message?: string
    text?: string
    blocked?: boolean
    llmCalls?: number
    promptVersion?: string
    modelName?: string | null
    usage?: { promptTokens: number | null; completionTokens: number | null; totalTokens: number | null } | null
    arguments?: unknown
    result?: unknown
    card?: { type: string; data: unknown }
  }
  durationMs: number
  timestamp: number
}
