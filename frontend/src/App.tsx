import { Navigate, Route, Routes } from 'react-router-dom'
import { DashboardLayout } from './layouts/DashboardLayout.tsx'
import { CollectionPointsPage } from './pages/CollectionPointsPage.tsx'
import { DashboardPage } from './pages/DashboardPage.tsx'
import { DeliveriesPage } from './pages/DeliveriesPage.tsx'
import { InventoryPage } from './pages/InventoryPage.tsx'
import { ShelterRequestsPage } from './pages/ShelterRequestsPage.tsx'
import { SmartAllocationPage } from './pages/SmartAllocationPage.tsx'
import { AddDonationPage } from './pages/AddDonationPage.tsx'

export default function App() {
  return (
    <Routes>
      <Route element={<DashboardLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="add-donation" element={<AddDonationPage />} />
        <Route path="collection-points" element={<CollectionPointsPage />} />
        <Route path="inventory" element={<InventoryPage />} />
        <Route path="shelter-requests" element={<ShelterRequestsPage />} />
        <Route path="smart-allocation" element={<SmartAllocationPage />} />
        <Route path="deliveries" element={<DeliveriesPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
