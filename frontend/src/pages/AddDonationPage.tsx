
import { useState } from 'react'
import { PackagePlus } from 'lucide-react'
import { ActionButton } from '../components/action-button/ActionButton.tsx'
import { useToast } from '../hooks/useToast.ts'
import page from './page.module.css'
import styles from './AddDonationPage.module.css'

const API_URL = 'http://localhost:8080/api/donations'

interface DonationResponse {
  success: boolean
  message?: string
  data: {
    id: string
    title: string
  }
}

export function AddDonationPage() {
  const toast = useToast()

  const [donorId, setDonorId] = useState('donor-2')
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [category, setCategory] = useState('WINTER_ESSENTIALS')
  const [quantity, setQuantity] = useState('1')
  const [location, setLocation] = useState('')
  const [loading, setLoading] = useState(false)

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    if (!donorId.trim() || !title.trim() || !location.trim()) {
      toast.error('Missing information', 'Please fill in all required fields.')
      return
    }

    const quantityValue = Number(quantity)

    if (!Number.isInteger(quantityValue) || quantityValue < 1) {
      toast.error('Invalid quantity', 'Quantity must be at least 1.')
      return
    }

    setLoading(true)

    try {
      const response = await fetch(API_URL, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          donorId: donorId.trim(),
          title: title.trim(),
          description: description.trim(),
          category,
          quantity: quantityValue,
          location: location.trim(),
        }),
      })

      const result = (await response.json()) as DonationResponse

      if (!response.ok) {
        throw new Error(result.message ?? `Request failed (${response.status})`)
      }

      toast.success('Donation added successfully', result.data.title)

      setTitle('')
      setDescription('')
      setCategory('WINTER_ESSENTIALS')
      setQuantity('1')
      setLocation('')
    } catch (error) {
      toast.error(
        'Could not add donation',
        error instanceof Error ? error.message : 'Something went wrong.',
      )
    } finally {
      setLoading(false)
    }
  }

  return (
    <section className={page.page}>
      <header className={page.header}>
        <h1>Add Donation</h1>
        <p className={page.lede}>
          Register a new donation and make it available for shelter allocation.
        </p>
      </header>

      <form className={styles.form} onSubmit={handleSubmit}>
        <div className={styles.heading}>
          <PackagePlus size={22} />
          <div>
            <h2>Donation details</h2>
            <p>Enter the details of the items being donated.</p>
          </div>
        </div>

        <div className={styles.grid}>
          <label className={styles.field}>
            Donor ID *
            <input
              value={donorId}
              onChange={(event) => setDonorId(event.target.value)}
              placeholder="e.g. donor-2"
              required
            />
          </label>

          <label className={styles.field}>
            Donation title *
            <input
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="e.g. Winter Jackets"
              required
            />
          </label>

          <label className={styles.field}>
            Category *
            <select
              value={category}
              onChange={(event) => setCategory(event.target.value)}
              required
            >
              <option value="WINTER_ESSENTIALS">Winter essentials</option>
              <option value="CLOTHING">Clothing</option>
              <option value="FOOD">Food</option>
              <option value="BOOKS_AND_STATIONERY">Books and stationery</option>
              <option value="HOUSEHOLD_ITEMS">Household items</option>
              <option value="OTHERS">Others</option>
            </select>
          </label>

          <label className={styles.field}>
            Quantity *
            <input
              type="number"
              min="1"
              step="1"
              value={quantity}
              onChange={(event) => setQuantity(event.target.value)}
              required
            />
          </label>

          <label className={`${styles.field} ${styles.fullWidth}`}>
            Location *
            <input
              value={location}
              onChange={(event) => setLocation(event.target.value)}
              placeholder="Enter collection or storage location"
              required
            />
          </label>

          <label className={`${styles.field} ${styles.fullWidth}`}>
            Description
            <textarea
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              placeholder="Add details about the donation..."
              rows={4}
            />
          </label>
        </div>

        <div className={styles.footer}>
          <ActionButton type="submit" loading={loading} icon={PackagePlus}>
            Add donation
          </ActionButton>
        </div>
      </form>
    </section>
  )
}
