import { useId } from 'react'
import type { LucideIcon } from 'lucide-react'
import styles from './StatCard.module.css'

export interface StatTrend {
  /** Signed change, such as 12.4 or -8. */
  percentage: number
  /** What the percentage is measured against, such as "vs last week". */
  comparison: string
}

export interface StatMeter {
  /** Current value from 0 to 100. */
  value: number
  /** Accessible description of what the meter represents. */
  label: string
}

export type StatAccent = 'forest' | 'amber' | 'terracotta'

export interface StatCardProps {
  icon: LucideIcon
  label: string
  value: number
  trend?: StatTrend
  /** Decreases count as a favorable change. */
  lowerIsBetter?: boolean
  formatValue?: (value: number) => string
  accent?: StatAccent
  sparkline?: readonly number[]
  meter?: StatMeter
  context?: string
}

const valueFormat = new Intl.NumberFormat('en-US')
const percentFormat = new Intl.NumberFormat('en-US', { maximumFractionDigits: 1 })

export function StatCard({
  icon: Icon,
  label,
  value,
  trend,
  lowerIsBetter = false,
  formatValue = (next) => valueFormat.format(next),
  accent = 'forest',
  sparkline,
  meter,
  context,
}: StatCardProps) {
  const labelId = useId()
  const tone = trend ? trendTone(trend.percentage, lowerIsBetter) : 'neutral'
  const direction = !trend || trend.percentage === 0 ? 'Unchanged' : trend.percentage > 0 ? 'Increased' : 'Decreased'
  const sign = !trend || trend.percentage === 0 ? '' : trend.percentage > 0 ? '+' : '-'
  const meterValue = meter ? Math.min(100, Math.max(0, Math.round(meter.value))) : null
  const sparklinePoints = sparkline ? buildSparklinePoints(sparkline) : null

  return (
    <section className={styles.card} data-accent={accent} aria-labelledby={labelId}>
      <div className={styles.top}>
        <h2 id={labelId} className={styles.label}>
          {label}
        </h2>
        <span className={styles.icon} aria-hidden="true">
          <Icon size={16} strokeWidth={1.9} />
        </span>
      </div>

      <div className={styles.valueRow}>
        <div className={styles.valueBlock}>
          <p className={styles.value}>{formatValue(value)}</p>
          {sparklinePoints ? <Sparkline points={sparklinePoints} /> : null}
        </div>

        {trend ? (
          <p className={styles.trendLine}>
            <span className={styles.trend} data-tone={tone}>
              <span className="sr-only">{direction} by </span>
              {sign}
              {percentFormat.format(Math.abs(trend.percentage))}%
            </span>
            <span className={styles.comparison}>{trend.comparison}</span>
          </p>
        ) : context ? (
          <p className={styles.context}>{context}</p>
        ) : null}
      </div>

      {meter && meterValue !== null ? (
        <div className={styles.meterRow}>
          <div
            className={styles.meter}
            role="meter"
            aria-label={meter.label}
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={meterValue}
            aria-valuetext={`${meterValue}%`}
          >
            <span className={styles.meterFill} style={{ width: `${meterValue}%` }} />
          </div>
          <span className={styles.meterValue}>{meterValue}%</span>
        </div>
      ) : null}
    </section>
  )
}

function Sparkline({ points }: { points: string }) {
  return (
    <svg className={styles.sparkline} viewBox="0 0 96 36" preserveAspectRatio="none" aria-hidden="true">
      <polygon className={styles.sparkArea} points={`0,36 ${points} 96,36`} />
      <polyline className={styles.sparkLine} points={points} />
    </svg>
  )
}

function buildSparklinePoints(values: readonly number[]): string | null {
  if (values.length < 2) return null
  const min = Math.min(...values)
  const max = Math.max(...values)
  const range = max - min || 1
  const stepX = 96 / (values.length - 1)
  return values
    .map((value, index) => {
      const x = index * stepX
      const y = 4 + (1 - (value - min) / range) * 28
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
}

function trendTone(percentage: number, lowerIsBetter: boolean): 'positive' | 'negative' | 'neutral' {
  if (percentage === 0) return 'neutral'
  const increased = percentage > 0
  const favorable = lowerIsBetter ? !increased : increased
  return favorable ? 'positive' : 'negative'
}
