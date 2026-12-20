import { House, LayoutDashboard, MapPin, PackagePlus, Truck, Warehouse, Waypoints } from 'lucide-react'

import type { NavGroup, NavItem } from '../types/navigation.ts'

export const navGroups: readonly NavGroup[] = [
  { id: 'overview', label: 'OVERVIEW' },
  { id: 'supply', label: 'SUPPLY & NEEDS' },
  { id: 'dispatch', label: 'DISPATCH' },
]

export const dashboardNav: readonly NavItem[] = [
  { label: 'Dashboard', to: '/', icon: LayoutDashboard, end: true, group: 'overview' },
  { label: 'Collection Points', to: '/collection-points', icon: MapPin, group: 'supply' },
  { label: 'Inventory', to: '/inventory', icon: Warehouse, group: 'supply' },
  { label: 'Shelter Requests', to: '/shelter-requests', icon: House, group: 'supply' },
  { label: 'Match & Assign', to: '/smart-allocation', icon: Waypoints, group: 'dispatch' },
  { label: 'Deliveries', to: '/deliveries', icon: Truck, group: 'dispatch' },
  { label: 'Add Donation', to: '/add-donation', icon: PackagePlus, group: 'supply' },
]

export const sectionCopy: Record<string, { title: string; summary: string }> = {
  '/collection-points': {
    title: 'Collection Points',
    summary: 'Drop-off sites taking coats, blankets, and winter kits.',
  },
  '/inventory': {
    title: 'Inventory',
    summary: 'Sorted donations ready to match with shelter requests.',
  },
  '/shelter-requests': {
    title: 'Shelter Requests',
    summary: 'Open needs from shelters, ranked by urgency.',
  },
  '/smart-allocation': {
    title: 'Match & Assign',
    summary: 'Match available stock to nearby shelter requests, then confirm dispatch.',
  },
  '/deliveries': {
    title: 'Deliveries',
    summary: 'Runs that are staged, in transit, or already handed off.',
  },
}

export function activeNavItem(pathname: string, items: readonly NavItem[]): NavItem | undefined {
  return items.find((item) => {
    if (item.end || item.to === '/') return pathname === item.to
    return pathname === item.to || pathname.startsWith(`${item.to}/`)
  })
}
