import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout.jsx'
import { Dashboard, PlaceholderPage } from './pages/Pages.jsx'
import GenerateOfferLetter from './pages/GenerateOfferLetter.jsx'

export default function App() {
  return <Routes><Route element={<AppLayout />}><Route index element={<Dashboard />} /><Route path="companies" element={<PlaceholderPage section="companies" />} /><Route path="templates" element={<PlaceholderPage section="templates" />} /><Route path="generate" element={<GenerateOfferLetter />} /><Route path="documents" element={<PlaceholderPage section="documents" />} /><Route path="settings" element={<PlaceholderPage section="settings" />} /><Route path="*" element={<Navigate to="/" replace />} /></Route></Routes>
}
