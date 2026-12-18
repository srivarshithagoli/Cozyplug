import { useRef } from 'react'
import { Search, X } from 'lucide-react'
import styles from './SearchField.module.css'

export interface SearchFieldProps {
  value: string
  onChange: (value: string) => void
  ariaLabel: string
  placeholder?: string
  className?: string
}

export function SearchField({ value, onChange, ariaLabel, placeholder, className }: SearchFieldProps) {
  const inputRef = useRef<HTMLInputElement>(null)
  const classes = className ? `${styles.wrap} ${className}` : styles.wrap

  return (
    <div className={classes} role="search">
      <Search className={styles.icon} size={16} strokeWidth={2} aria-hidden="true" />
      <input
        ref={inputRef}
        className={styles.input}
        type="search"
        value={value}
        aria-label={ariaLabel}
        placeholder={placeholder}
        autoComplete="off"
        spellCheck={false}
        onChange={(event) => onChange(event.target.value)}
      />
      {value ? (
        <button
          type="button"
          className={styles.clear}
          aria-label="Clear search"
          onClick={() => {
            onChange('')
            inputRef.current?.focus()
          }}
        >
          <X size={14} strokeWidth={2.25} aria-hidden="true" />
        </button>
      ) : null}
    </div>
  )
}
