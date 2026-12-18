import { useEffect, useMemo, useState } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Menu } from 'lucide-react'
import { CommandModal, type CommandItem } from '../components/command-modal/CommandModal.tsx'
import { SidebarNav } from '../components/sidebar/SidebarNav.tsx'
import { activeNavItem, dashboardNav } from '../config/navigation.ts'
import { deliveries } from '../data/deliveries.ts'
import { shelterRequests } from '../data/shelterRequests.ts'
import { mobileNavQuery, useMediaQuery } from '../hooks/useMediaQuery.ts'
import type { NavBadge, SidebarUser } from '../types/navigation.ts'
import styles from './DashboardLayout.module.css'

const coordinator: SidebarUser = {
  name: 'Jordan Hale',
  role: 'Night coordinator',
  initials: 'JH',
}

const urgentRequestCount = shelterRequests.filter(
  (request) => request.status === 'critical' || request.status === 'high',
).length
const deliveryAttentionCount = deliveries.filter(
  (delivery) => delivery.status === 'delayed' || delivery.status === 'in-transit',
).length

const sidebarBadges: Readonly<Partial<Record<string, NavBadge>>> = {
  '/shelter-requests': {
    count: urgentRequestCount,
    tone: 'terracotta',
    description: 'urgent shelter requests',
  },
  '/deliveries': {
    count: deliveryAttentionCount,
    tone: 'amber',
    description: 'delayed or in-transit deliveries',
  },
}

export function DashboardLayout() {
  const isMobile = useMediaQuery(mobileNavQuery)
  const [collapsed, setCollapsed] = useState(false)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [commandOpen, setCommandOpen] = useState(false)
  const [wasMobile, setWasMobile] = useState(isMobile)
  const { pathname } = useLocation()
  const navigate = useNavigate()

  const commands = useMemo<CommandItem[]>(
    () =>
      dashboardNav.map((item) => ({
        id: item.to,
        label: item.label,
        group: 'Navigate',
        icon: item.icon,
        keywords: ['go to', 'open', item.label.toLowerCase()],
        onSelect: () => navigate(item.to),
      })),
    [navigate],
  )

  if (wasMobile !== isMobile) {
    setWasMobile(isMobile)
    if (!isMobile) setMobileOpen(false)
  }

  useEffect(() => {
    const current = activeNavItem(pathname, dashboardNav)
    document.title = current ? `${current.label} · CozyPlug` : 'CozyPlug'
  }, [pathname])

  return (
    <div className={styles.shell}>
      <a className={styles.skip} href="#main">
        Skip to content
      </a>
      <SidebarNav
        items={dashboardNav}
        badges={sidebarBadges}
        user={coordinator}
        collapsed={collapsed}
        onCollapsedChange={setCollapsed}
        isMobile={isMobile}
        mobileOpen={mobileOpen}
        onMobileOpenChange={setMobileOpen}
      />
      <div className={styles.content}>
        {isMobile ? (
          <header className={styles.mobileBar}>
            <button
              type="button"
              className={styles.menuButton}
              aria-label="Open navigation"
              aria-expanded={mobileOpen}
              aria-controls="primary-nav"
              onClick={() => setMobileOpen(true)}
            >
              <Menu size={20} aria-hidden="true" />
            </button>
            <span className={styles.mobileBrand}>CozyPlug</span>
          </header>
        ) : null}
        <main id="main" className={styles.main}>
          <Outlet />
        </main>
      </div>
      <CommandModal
        open={commandOpen}
        onOpenChange={setCommandOpen}
        commands={commands}
        title="Command menu"
        placeholder="Jump to a page…"
        emptyTitle="No matching pages"
        emptyDescription="Try a page name such as inventory or deliveries."
      />
    </div>
  )
}
