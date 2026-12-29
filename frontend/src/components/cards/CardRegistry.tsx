import type { ComponentType } from 'react'

type Card = { type: string; data: unknown }
const plugins = new Map<string, ComponentType<{ data: unknown }>>()

export const CardRegistry = {
  register(type: string, component: ComponentType<{ data: unknown }>) {
    plugins.set(type, component)
  },
  render(card: Card) {
    const Component = plugins.get(card.type)
    return Component ? <Component data={card.data} /> : null
  },
}
