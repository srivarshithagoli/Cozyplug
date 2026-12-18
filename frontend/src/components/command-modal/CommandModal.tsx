import { Fragment, useEffect, useId, useMemo, useRef, useState, type KeyboardEvent } from 'react'
import { createPortal } from 'react-dom'
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion'
import { CornerDownLeft, Search, SearchX, type LucideIcon } from 'lucide-react'
import { useDialogFocus } from '../../hooks/useDialogFocus.ts'
import styles from './CommandModal.module.css'

export interface CommandItem {
  id: string
  label: string
  group?: string
  hint?: string
  keywords?: readonly string[]
  icon?: LucideIcon
  onSelect: () => void
}

export interface CommandModalProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  commands: readonly CommandItem[]
  title?: string
  placeholder?: string
  emptyTitle?: string
  emptyDescription?: string
}

export function CommandModal({
  open,
  onOpenChange,
  commands,
  title = 'Command menu',
  placeholder = 'Search commands…',
  emptyTitle = 'No matching commands',
  emptyDescription = 'Try a different keyword.',
}: CommandModalProps) {
  const reduceMotion = useReducedMotion()
  const listId = useId()
  const [query, setQuery] = useState('')
  const [activeIndex, setActiveIndex] = useState(0)
  const panelRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLInputElement>(null)
  const listRef = useRef<HTMLDivElement>(null)

  const normalizedQuery = query.trim().toLowerCase()

  const filtered = useMemo(() => {
    if (!normalizedQuery) return commands
    return commands.filter((command) => {
      const haystack = [command.label, command.group ?? '', command.hint ?? '', ...(command.keywords ?? [])]
      return haystack.some((value) => value.toLowerCase().includes(normalizedQuery))
    })
  }, [commands, normalizedQuery])

  const safeIndex = filtered.length === 0 ? -1 : Math.min(activeIndex, filtered.length - 1)

  const closeAndReset = () => {
    setQuery('')
    setActiveIndex(0)
    onOpenChange(false)
  }

  useDialogFocus({
    active: open,
    containerRef: panelRef,
    onClose: closeAndReset,
    initialFocusRef: inputRef,
  })

  useEffect(() => {
    const handleShortcut = (event: globalThis.KeyboardEvent) => {
      if (event.repeat || event.altKey) return
      if (!(event.metaKey || event.ctrlKey) || event.key.toLowerCase() !== 'k') return
      event.preventDefault()
      if (open) {
        setQuery('')
        setActiveIndex(0)
      }
      onOpenChange(!open)
    }

    window.addEventListener('keydown', handleShortcut)
    return () => window.removeEventListener('keydown', handleShortcut)
  }, [open, onOpenChange])

  useEffect(() => {
    if (!open || safeIndex < 0) return
    const option = listRef.current?.querySelector<HTMLElement>(`[data-option-index="${safeIndex}"]`)
    option?.scrollIntoView({ block: 'nearest' })
  }, [open, safeIndex])

  const selectCommand = (command: CommandItem) => {
    setQuery('')
    setActiveIndex(0)
    onOpenChange(false)
    command.onSelect()
  }

  const handleInputKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.nativeEvent.isComposing) return

    if (event.key === 'ArrowDown') {
      event.preventDefault()
      if (filtered.length > 0) setActiveIndex((safeIndex + 1) % filtered.length)
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      if (filtered.length > 0) setActiveIndex((safeIndex - 1 + filtered.length) % filtered.length)
    } else if (event.key === 'Enter') {
      event.preventDefault()
      const command = filtered[safeIndex]
      if (command) selectCommand(command)
    }
  }

  if (typeof document === 'undefined') return null

  const optionId = (index: number) => `${listId}-option-${index}`
  const panelMotion = reduceMotion
    ? { initial: { opacity: 0 }, animate: { opacity: 1 }, exit: { opacity: 0 }, transition: { duration: 0 } }
    : {
        initial: { opacity: 0, y: -10, scale: 0.98 },
        animate: { opacity: 1, y: 0, scale: 1 },
        exit: { opacity: 0, y: -8, scale: 0.98 },
        transition: { duration: 0.18, ease: [0.2, 0.8, 0.2, 1] as const },
      }

  return createPortal(
    <AnimatePresence>
      {open ? (
        <div className={styles.root}>
          <motion.button
            key="command-backdrop"
            type="button"
            className={styles.backdrop}
            aria-label="Close command menu"
            tabIndex={-1}
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: reduceMotion ? 0 : 0.16 }}
            onClick={closeAndReset}
          />

          <motion.div
            key="command-panel"
            ref={panelRef}
            className={styles.panel}
            role="dialog"
            aria-modal="true"
            aria-label={title}
            tabIndex={-1}
            {...panelMotion}
          >
            <div className={styles.searchRow}>
              <Search className={styles.searchIcon} size={18} strokeWidth={2} aria-hidden="true" />
              <input
                ref={inputRef}
                className={styles.input}
                type="text"
                role="combobox"
                aria-label={title}
                aria-expanded="true"
                aria-controls={listId}
                aria-autocomplete="list"
                aria-activedescendant={safeIndex >= 0 ? optionId(safeIndex) : undefined}
                placeholder={placeholder}
                value={query}
                autoComplete="off"
                spellCheck={false}
                onChange={(event) => {
                  setQuery(event.target.value)
                  setActiveIndex(0)
                }}
                onKeyDown={handleInputKeyDown}
              />
              <kbd className={styles.kbd}>Esc</kbd>
            </div>

            <div ref={listRef} id={listId} className={styles.list} role="listbox" aria-label="Commands">
              {filtered.length === 0 ? (
                <div className={styles.empty} role="status">
                  <span className={styles.emptyIcon} aria-hidden="true">
                    <SearchX size={22} strokeWidth={1.75} />
                  </span>
                  <p className={styles.emptyTitle}>{emptyTitle}</p>
                  <p className={styles.emptyDescription}>{emptyDescription}</p>
                </div>
              ) : (
                filtered.map((command, index) => {
                  const showGroup = Boolean(command.group) && filtered[index - 1]?.group !== command.group
                  const Icon = command.icon
                  const isActive = index === safeIndex

                  return (
                    <Fragment key={command.id}>
                      {showGroup ? (
                        <div className={styles.groupLabel} role="presentation">
                          {command.group}
                        </div>
                      ) : null}
                      <div
                        id={optionId(index)}
                        data-option-index={index}
                        role="option"
                        aria-selected={isActive}
                        data-active={isActive ? 'true' : undefined}
                        className={styles.option}
                        onMouseEnter={() => setActiveIndex(index)}
                        onMouseDown={(event) => event.preventDefault()}
                        onClick={() => selectCommand(command)}
                      >
                        {Icon ? (
                          <span className={styles.optionIcon} aria-hidden="true">
                            <Icon size={16} strokeWidth={1.9} />
                          </span>
                        ) : null}
                        <span className={styles.optionLabel}>{command.label}</span>
                        {command.hint ? <span className={styles.hint}>{command.hint}</span> : null}
                        {isActive ? (
                          <CornerDownLeft className={styles.enterIcon} size={14} aria-hidden="true" />
                        ) : null}
                      </div>
                    </Fragment>
                  )
                })
              )}
            </div>

            <footer className={styles.footer}>
              <span className={styles.legend}>
                <kbd className={styles.footerKbd}>↑</kbd>
                <kbd className={styles.footerKbd}>↓</kbd>
                Navigate
              </span>
              <span className={styles.legend}>
                <kbd className={styles.footerKbd}>↵</kbd>
                Select
              </span>
              <span className={styles.legend}>
                <kbd className={styles.footerKbd}>Esc</kbd>
                Close
              </span>
              <span className={styles.shortcutHint}>Ctrl/⌘ K</span>
            </footer>
          </motion.div>
        </div>
      ) : null}
    </AnimatePresence>,
    document.body,
  )
}
