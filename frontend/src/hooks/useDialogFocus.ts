import { useEffect, useRef, type RefObject } from 'react'

const focusableSelector = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(', ')

interface UseDialogFocusOptions<T extends HTMLElement> {
  active: boolean
  containerRef: RefObject<T | null>
  onClose: () => void
  initialFocusRef?: RefObject<HTMLElement | null>
}

/**
 * Locks page scroll, traps tab focus, closes on Escape, and restores focus
 * for any modal surface (drawer, command palette, etc.).
 */
export function useDialogFocus<T extends HTMLElement>({
  active,
  containerRef,
  onClose,
  initialFocusRef,
}: UseDialogFocusOptions<T>): void {
  const onCloseRef = useRef(onClose)

  useEffect(() => {
    onCloseRef.current = onClose
  }, [onClose])

  useEffect(() => {
    if (!active) return
    const container = containerRef.current
    if (!container) return

    const previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    const getFocusable = () =>
      [...container.querySelectorAll<HTMLElement>(focusableSelector)].filter(
        (node) => !node.hasAttribute('hidden') && node.getAttribute('aria-hidden') !== 'true',
      )

    const initialTarget = initialFocusRef?.current ?? getFocusable()[0] ?? container
    initialTarget.focus()

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault()
        onCloseRef.current()
        return
      }

      if (event.key !== 'Tab') return

      const nodes = getFocusable()
      if (nodes.length === 0) {
        event.preventDefault()
        container.focus()
        return
      }

      const first = nodes[0]
      const last = nodes[nodes.length - 1]
      const activeElement = document.activeElement

      if (event.shiftKey && (activeElement === first || activeElement === container)) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }

    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      document.body.style.overflow = previousOverflow
      previouslyFocused?.focus()
    }
  }, [active, containerRef, initialFocusRef])
}
