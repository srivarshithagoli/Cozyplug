import { ChevronDown } from 'lucide-react'
import styles from './FilterSelect.module.css'

export interface FilterOption {
  value: string
  label: string
}

export interface FilterSelectProps {
  label: string
  value: string
  options: readonly FilterOption[]
  onChange: (value: string) => void
  className?: string
}

export function FilterSelect({ label, value, options, onChange, className }: FilterSelectProps) {
  const classes = className ? `${styles.wrap} ${className}` : styles.wrap

  return (
    <div className={classes}>
      <select
        className={styles.select}
        aria-label={label}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      >
        {options.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
      <ChevronDown className={styles.icon} size={15} strokeWidth={2} aria-hidden="true" />
    </div>
  )
}
