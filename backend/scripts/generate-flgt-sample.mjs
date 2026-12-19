import { mkdir, writeFile } from 'node:fs/promises'
import path from 'node:path'

const api = process.env.API_BASE_URL || 'http://localhost:8080'
const output = path.resolve('target')
const sample = {
  company: 'FLGT',
  offerDate: '2026-12-17',
  employeeName: 'Alex Sample',
  salutation: 'Ms',
  nationality: 'Sample',
  passportNumber: 'TEST123456',
  mobile: '+971 50 123 4567',
  email: 'template-test@example.test',
  designation: 'Logistics Coordinator',
  totalMonthlySalary: 6000,
  basicSalary: 2400,
  otherAllowance: 3600,
  totalMonthlySalaryInWords: 'Six Thousand UAE Dirhams Only',
  noticePeriodDays: '30',
  jobTitle: 'Logistics Coordinator',
  department: 'Operations',
  reportingTo: 'Operations Manager',
  experienceLevel: 'Experienced',
  rolePurpose: 'Manage daily logistics operations.',
  keyResponsibilities: 'Coordinate inbound deliveries.\nMaintain dispatch records.',
  performanceMeasures: 'Meet agreed delivery targets.',
  requirements: 'Valid UAE driving licence.',
}

const response = await fetch(`${api}/api/offer-letters`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(sample),
})
const result = await response.json()
if (!response.ok) throw new Error(`Generation failed (${response.status}): ${JSON.stringify(result)}`)

await mkdir(output, { recursive: true })
for (const [url, filename] of [
  [result.docxDownloadUrl, 'flgt-generated-sample.docx'],
  [result.pdfDownloadUrl, 'flgt-generated-sample.pdf'],
]) {
  const file = await fetch(`${api}${url}`)
  if (!file.ok) throw new Error(`Download failed (${file.status}) for ${url}`)
  const bytes = Buffer.from(await file.arrayBuffer())
  await writeFile(path.join(output, filename), bytes)
  process.stdout.write(`${path.join(output, filename)} (${bytes.length} bytes)\n`)
}
