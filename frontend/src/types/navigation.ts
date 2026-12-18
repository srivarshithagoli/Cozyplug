import type { LucideIcon } from 'lucide-react'

export type NavGroupId = 'overview' | 'supply' | 'dispatch'

export interface NavItem {
  label: string
  to: string
  icon: LucideIcon
  /** Match only the exact path. Use for the dashboard index route. */
  end?: boolean
  group?: NavGroupId
}

export interface NavGroup {
  id: NavGroupId
  label: string
}

export interface NavBadge {
  count: number
  tone: 'terracotta' | 'amber'
  description: string
}

export interface SidebarUser {
  name: string
  role: string
  initials: string
}
