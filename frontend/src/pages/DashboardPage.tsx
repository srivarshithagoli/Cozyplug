import { CircleCheck, House, Package, Truck, type LucideIcon } from 'lucide-react'
import winterKnitwear from '../assets/winter-knitwear.jpg'
import { Badge, type BadgeTone } from '../components/badge/Badge.tsx'
import { StatCard, type StatAccent, type StatTrend } from '../components/stat-card/StatCard.tsx'
import { StatusBadge } from '../components/status-badge/StatusBadge.tsx'
import { inventoryItems } from '../data/inventory.ts'
import type { InventoryStatus } from '../types/inventory.ts'
import type { RequestStatus } from '../types/status.ts'
import { formatNumber } from '../utils/format.ts'
import { inventoryImage, itemCoats, siteElmYouth } from '../utils/imagery.ts'
import styles from './DashboardPage.module.css'
import page from './page.module.css'

interface BoardStat {
  id: string
  icon: LucideIcon
  label: string
  value: number
  trend: StatTrend
  lowerIsBetter?: boolean
  accent: StatAccent
  sparkline: readonly number[]
}

const boardStats: BoardStat[] = [
  {
    id: 'received',
    icon: Package,
    label: 'Donations received',
    value: 1284,
    accent: 'forest',
    sparkline: [860, 930, 990, 1040, 1080, 1150, 1210, 1284],
    trend: { percentage: 12.4, comparison: 'vs last week' },
  },
  {
    id: 'open',
    icon: House,
    label: 'Open shelter requests',
    value: 37,
    accent: 'terracotta',
    sparkline: [52, 48, 45, 43, 41, 40, 38, 37],
    lowerIsBetter: true,
    trend: { percentage: -8.1, comparison: 'vs last week' },
  },
  {
    id: 'transit',
    icon: Truck,
    label: 'Deliveries in transit',
    value: 14,
    accent: 'amber',
    sparkline: [8, 9, 11, 10, 12, 13, 12, 14],
    trend: { percentage: 3, comparison: 'vs yesterday' },
  },
  {
    id: 'fulfilled',
    icon: CircleCheck,
    label: 'Requests fulfilled',
    value: 86,
    accent: 'forest',
    sparkline: [58, 62, 66, 70, 74, 79, 82, 86],
    trend: { percentage: 5.6, comparison: 'vs last week' },
  },
]

const shelterQueue: { id: string; shelter: string; need: string; status: RequestStatus }[] = [
  { id: 'north', shelter: 'North Hall', need: 'Adult coats', status: 'critical' },
  { id: 'river', shelter: 'River Street', need: 'Blankets', status: 'high' },
  { id: 'elm', shelter: 'Elm House', need: 'Kids boots', status: 'open' },
  { id: 'harbor', shelter: 'Harbor Annex', need: 'Wool socks', status: 'in-transit' },
  { id: 'cedar', shelter: 'Cedar Shelter', need: 'Winter kits', status: 'fulfilled' },
]

const inventoryStatusLabels: Record<InventoryStatus, string> = {
  available: 'Available',
  reserved: 'Reserved',
  low: 'Low stock',
}

const inventoryStatusTones: Record<InventoryStatus, BadgeTone> = {
  available: 'positive',
  reserved: 'transit',
  low: 'negative',
}

const recentlySorted = [...inventoryItems]
  .sort((left, right) => new Date(right.receivedAt).getTime() - new Date(left.receivedAt).getTime())
  .slice(0, 5)

export function DashboardPage() {
  return (
    <section className={`${page.page} ${page.dashboardPage}`}>
      <header className={styles.hero}>
        <div className={styles.heroCopy}>
          <p className={styles.kicker}>Winter drive · Tonight&apos;s route</p>
          <h1>A warm coat, sorted and sent before dark.</h1>
          <p className={styles.heroLede}>
            CozyPlug keeps the winter drive moving from the first drop-off box to the shelter door.
            Here is what still needs sorting, matching, and a ride tonight.
          </p>
          <p className={styles.urgentNote}>
            <span className={styles.urgentTag}>Urgent need</span>
            Adult coats are down to the last rack at North Hall. Two more boxes would cover the
            evening intake.
          </p>
        </div>

        <div className={styles.photoSpread}>
          <figure className={styles.photoMain}>
            <img
              src={winterKnitwear}
              alt="A stack of folded knitted sweaters and scarves in cream, brown, and forest tones, with knitting needles resting on top."
            />
            <figcaption>
              Knits from the Saturday drop-off, sorted for North Hall.
              <span>Photo: Vlada Karpovich / Pexels</span>
            </figcaption>
          </figure>
          <div className={styles.photoPair}>
            <figure className={styles.photoTile}>
              <img
                src={siteElmYouth}
                alt="Volunteers sorting donated winter clothing and packing boxes at a community site."
              />
              <figcaption>Sorting night at Elm House</figcaption>
            </figure>
            <figure className={styles.photoTile}>
              <img
                src={itemCoats}
                alt="A rack of winter coats ready to be sorted for shelter requests."
              />
              <figcaption>Coats ready for North Hall</figcaption>
            </figure>
          </div>
        </div>
      </header>

      <div className={styles.stats}>
        {boardStats.map((stat) => (
          <StatCard
            key={stat.id}
            icon={stat.icon}
            label={stat.label}
            value={stat.value}
            trend={stat.trend}
            lowerIsBetter={stat.lowerIsBetter}
            accent={stat.accent}
            sparkline={stat.sparkline}
          />
        ))}
      </div>

      <section className={styles.recent} aria-labelledby="recently-sorted-heading">
        <header className={styles.recentHeader}>
          <div>
            <p className={styles.sectionKicker}>Fresh off the sorting table</p>
            <h2 id="recently-sorted-heading">Recently sorted</h2>
          </div>
          <p className={styles.panelNote}>Newest lots ready for matching.</p>
        </header>
        <ul className={styles.recentStrip}>
          {recentlySorted.map((item) => (
            <li key={item.id} className={styles.recentCard}>
              <div className={styles.recentMedia}>
                <img
                  src={inventoryImage(item)}
                  alt={`${item.name} sorted for the winter drive`}
                  loading="lazy"
                />
              </div>
              <div className={styles.recentBody}>
                <p className={styles.recentCategory}>{item.category}</p>
                <p className={styles.recentName}>{item.name}</p>
                <div className={styles.recentMeta}>
                  <span>{formatNumber(item.quantity)} units</span>
                  <Badge tone={inventoryStatusTones[item.status]} dot>
                    {inventoryStatusLabels[item.status]}
                  </Badge>
                </div>
              </div>
            </li>
          ))}
        </ul>
      </section>

      <section className={styles.panel} aria-labelledby="shelter-queue-heading">
        <header className={styles.panelHeader}>
          <div>
            <p className={styles.sectionKicker}>On the board tonight</p>
            <h2 id="shelter-queue-heading">Shelter queue</h2>
          </div>
          <p className={styles.panelNote}>Five requests, ordered by urgency.</p>
        </header>
        <ul className={styles.queue}>
          {shelterQueue.map((request) => (
            <li key={request.id}>
              <div>
                <div className={styles.shelter}>{request.shelter}</div>
                <div className={styles.need}>{request.need}</div>
              </div>
              <StatusBadge status={request.status} />
            </li>
          ))}
        </ul>
      </section>
    </section>
  )
}
