import styles from './page.module.css'

export interface SectionPageProps {
  title: string
  summary: string
}

export function SectionPage({ title, summary }: SectionPageProps) {
  return (
    <section className={styles.page}>
      <header className={styles.header}>
        <h1>{title}</h1>
        <p className={styles.lede}>{summary}</p>
      </header>
    </section>
  )
}
