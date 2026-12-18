import { useEffect, useState } from 'react'
import { createPortal } from 'react-dom'
import { NavLink } from 'react-router-dom'
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion'
import { PanelLeftClose, PanelLeftOpen, X } from 'lucide-react'
import { navGroups } from '../../config/navigation.ts'
import type { NavBadge, NavItem, SidebarUser } from '../../types/navigation.ts'
import styles from './SidebarNav.module.css'

export interface SidebarNavProps {
  items: readonly NavItem[]
  badges?: Readonly<Partial<Record<string, NavBadge>>>
  user: SidebarUser
  collapsed: boolean
  onCollapsedChange: (collapsed: boolean) => void
  isMobile: boolean
  mobileOpen: boolean
  onMobileOpenChange: (open: boolean) => void
}

const widthTransition = { duration: 0.22, ease: [0.2, 0.8, 0.2, 1] as const }

export function SidebarNav({
  items,
  badges,
  user,
  collapsed,
  onCollapsedChange,
  isMobile,
  mobileOpen,
  onMobileOpenChange,
}: SidebarNavProps) {
  const reduceMotion = useReducedMotion()
  const dockedCollapsed = collapsed && !isMobile
  const drawerOpen = isMobile && mobileOpen

  useEffect(() => {
    if (!drawerOpen) return

    const aside = document.getElementById('primary-nav')
    const previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    const focusable = () =>
      aside ? [...aside.querySelectorAll<HTMLElement>('a[href], button:not([disabled])')] : []

    focusable()[0]?.focus()

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault()
        onMobileOpenChange(false)
        return
      }
      if (event.key !== 'Tab' || !aside) return
      const nodes = focusable()
      if (nodes.length === 0) return
      const first = nodes[0]
      const last = nodes[nodes.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }

    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      document.body.style.overflow = previousOverflow
      previouslyFocused?.focus()
    }
  }, [drawerOpen, onMobileOpenChange])

  const closeDrawer = () => {
    if (isMobile) onMobileOpenChange(false)
  }

  return (
    <>
      <AnimatePresence>
        {drawerOpen ? (
          <motion.button
            key="sidebar-backdrop"
            type="button"
            className={styles.backdrop}
            aria-label="Close navigation"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: reduceMotion ? 0 : 0.18 }}
            onClick={() => onMobileOpenChange(false)}
          />
        ) : null}
      </AnimatePresence>

      <motion.aside
        id="primary-nav"
        className={styles.sidebar}
        data-mode={isMobile ? 'mobile' : 'desktop'}
        data-collapsed={dockedCollapsed ? 'true' : 'false'}
        aria-label="Primary navigation"
        role={drawerOpen ? 'dialog' : undefined}
        aria-modal={drawerOpen ? true : undefined}
        inert={isMobile && !mobileOpen ? true : undefined}
        initial={false}
        animate={
          isMobile
            ? { x: mobileOpen ? 0 : -280, width: 240 }
            : { x: 0, width: collapsed ? 72 : 240 }
        }
        transition={reduceMotion ? { duration: 0 } : widthTransition}
      >
        <div className={styles.header}>
          <NavLink to="/" end className={styles.brand} aria-label="CozyPlug home" onClick={closeDrawer}>
            <BrandMark />
            <span className={dockedCollapsed ? styles.srOnly : styles.wordmark} aria-hidden="true">
              CozyPlug
            </span>
          </NavLink>
          {isMobile ? (
            <button
              type="button"
              className={styles.close}
              aria-label="Close navigation"
              onClick={() => onMobileOpenChange(false)}
            >
              <X size={18} aria-hidden="true" />
            </button>
          ) : (
            <CollapseButton
              collapsed={collapsed}
              onCollapsedChange={onCollapsedChange}
              showTooltip={dockedCollapsed}
            />
          )}
        </div>

        <nav className={styles.nav} aria-label="Sections">
          {navGroups.map((group) => {
            const groupItems = items.filter((item) => item.group === group.id)
            if (groupItems.length === 0) return null
            return (
              <div key={group.id} className={styles.group}>
                <p className={dockedCollapsed ? styles.srOnly : styles.groupLabel}>{group.label}</p>
                <div className={styles.groupItems}>
                  {groupItems.map((item) => (
                    <SidebarLink
                      key={item.to}
                      item={item}
                      badge={badges?.[item.to]}
                      showTooltip={dockedCollapsed}
                      onNavigate={closeDrawer}
                    />
                  ))}
                </div>
              </div>
            )
          })}
          {items
            .filter((item) => !item.group)
            .map((item) => (
              <SidebarLink
                key={item.to}
                item={item}
                badge={badges?.[item.to]}
                showTooltip={dockedCollapsed}
                onNavigate={closeDrawer}
              />
            ))}
        </nav>

        <footer className={styles.footer}>
          <ProfileBlock user={user} showTooltip={dockedCollapsed} />
        </footer>
      </motion.aside>
    </>
  )
}

function SidebarLink({
  item,
  badge,
  showTooltip,
  onNavigate,
}: {
  item: NavItem
  badge?: NavBadge
  showTooltip: boolean
  onNavigate: () => void
}) {
  const reduceMotion = useReducedMotion()
  const tooltip = useAnchorTooltip(showTooltip)
  const Icon = item.icon
  const hasBadge = Boolean(badge && badge.count > 0)
  const tooltipLabel =
    hasBadge && badge ? `${item.label} · ${badge.count} ${badge.description}` : item.label

  return (
    <NavLink
      to={item.to}
      end={item.end}
      className={styles.link}
      onClick={onNavigate}
      onMouseEnter={(event) => tooltip.show(event.currentTarget)}
      onMouseLeave={tooltip.hide}
      onFocus={(event) => tooltip.show(event.currentTarget)}
      onBlur={tooltip.hide}
    >
      {({ isActive }) => (
        <>
          {isActive ? (
            <motion.span
              layoutId="sidebar-active-indicator"
              className={styles.activeBar}
              transition={reduceMotion ? { duration: 0 } : { type: 'spring', stiffness: 480, damping: 36 }}
            />
          ) : null}
          <Icon size={20} strokeWidth={1.75} aria-hidden="true" />
          <span className={showTooltip ? styles.srOnly : styles.label}>{item.label}</span>
          {hasBadge && badge ? (
            <>
              <span className={styles.count} data-tone={badge.tone} aria-hidden="true">
                {badge.count}
              </span>
              <span className={styles.srOnly}>
                , {badge.count} {badge.description}
              </span>
            </>
          ) : null}
          <AnchoredTooltip label={tooltipLabel} position={tooltip.position} />
        </>
      )}
    </NavLink>
  )
}

function ProfileBlock({ user, showTooltip }: { user: SidebarUser; showTooltip: boolean }) {
  const tooltip = useAnchorTooltip(showTooltip)

  return (
    <div
      className={styles.profile}
      onMouseEnter={(event) => tooltip.show(event.currentTarget)}
      onMouseLeave={tooltip.hide}
    >
      <span className={styles.avatar} aria-hidden="true">
        {user.initials}
      </span>
      <span className={showTooltip ? styles.srOnly : styles.userCopy}>
        <span className={styles.userName}>{user.name}</span>
        <span className={styles.userRole}>{user.role}</span>
      </span>
      <AnchoredTooltip label={`${user.name}, ${user.role}`} position={tooltip.position} />
    </div>
  )
}

function CollapseButton({
  collapsed,
  onCollapsedChange,
  showTooltip,
}: {
  collapsed: boolean
  onCollapsedChange: (collapsed: boolean) => void
  showTooltip: boolean
}) {
  const tooltip = useAnchorTooltip(showTooltip)
  const label = collapsed ? 'Expand sidebar' : 'Collapse sidebar'

  return (
    <button
      type="button"
      className={styles.collapseIcon}
      aria-label={label}
      title={showTooltip ? undefined : label}
      aria-expanded={!collapsed}
      aria-controls="primary-nav"
      onClick={() => onCollapsedChange(!collapsed)}
      onMouseEnter={(event) => tooltip.show(event.currentTarget)}
      onMouseLeave={tooltip.hide}
      onFocus={(event) => tooltip.show(event.currentTarget)}
      onBlur={tooltip.hide}
    >
      {collapsed ? (
        <PanelLeftOpen size={16} aria-hidden="true" />
      ) : (
        <PanelLeftClose size={16} aria-hidden="true" />
      )}
      <AnchoredTooltip label={label} position={tooltip.position} />
    </button>
  )
}

function useAnchorTooltip(enabled: boolean) {
  const [position, setPosition] = useState<{ top: number; left: number } | null>(null)

  useEffect(() => {
    if (!position) return
    const hide = () => setPosition(null)
    window.addEventListener('resize', hide)
    window.addEventListener('scroll', hide, true)
    return () => {
      window.removeEventListener('resize', hide)
      window.removeEventListener('scroll', hide, true)
    }
  }, [position])

  return {
    position: enabled ? position : null,
    show(element: HTMLElement) {
      if (!enabled) return
      const rect = element.getBoundingClientRect()
      setPosition({ top: rect.top + rect.height / 2, left: rect.right + 12 })
    },
    hide() {
      setPosition(null)
    },
  }
}

function AnchoredTooltip({
  label,
  position,
}: {
  label: string
  position: { top: number; left: number } | null
}) {
  if (!position) return null
  return createPortal(
    <span className={styles.tooltip} style={{ top: position.top, left: position.left }} aria-hidden="true">
      {label}
    </span>,
    document.body,
  )
}

function BrandMark() {
  return (
    <span className={styles.mark} aria-hidden="true">
      CP
    </span>
  )
}
