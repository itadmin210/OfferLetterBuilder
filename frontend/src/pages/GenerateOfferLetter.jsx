import { useEffect, useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { AlertCircle, ArrowLeft, CheckCircle2, Download, FileText, LoaderCircle, RefreshCw } from 'lucide-react'
import { fetchGeneratedFile, generateOfferLetter } from '../api/client.js'

const optionalAmount = z.preprocess(
  value => value === '' || value === null || value === undefined ? undefined : value,
  z.coerce.number().min(0, 'Amount cannot be negative.').optional(),
)

const schema = z.object({
  company: z.enum(['FLGT', 'FRANK_FOODS']),
  offerDate: z.string().min(1, 'Enter the offer date.'),
  employeeName: z.string().trim().min(1, 'Enter the employee name.').max(120),
  salutation: z.enum(['Mr', 'Ms']),
  nationality: z.string().trim().min(1, 'Enter the nationality.').max(80),
  passportNumber: z.string().trim().min(1, 'Enter the passport number.').max(40),
  mobile: z.string().trim().min(1, 'Enter the mobile number.').max(40),
  email: z.string().email('Enter a valid email address.').max(150),
  designation: z.string().trim().min(1, 'Enter the designation.').max(120),
  totalMonthlySalary: z.coerce.number().positive('Enter a salary greater than zero.'),
  basicSalary: optionalAmount,
  otherAllowance: optionalAmount,
  totalMonthlySalaryInWords: z.string().trim().max(180).optional(),
  noticePeriodDays: z.enum(['30', '60']).optional(),
  acceptanceName: z.string().max(120).optional(),
  acceptanceDate: z.string().optional(),
  dateOfJoining: z.string().optional(),
  jobTitle: z.string().max(120).optional(),
  department: z.string().max(120).optional(),
  reportingTo: z.string().max(120).optional(),
  experienceLevel: z.string().max(80).optional(),
  rolePurpose: z.string().max(3000).optional(),
  keyResponsibilities: z.string().max(5000).optional(),
  performanceMeasures: z.string().max(3000).optional(),
  requirements: z.string().max(3000).optional(),
  salaryCurrency: z.string().trim().min(1).max(8).optional(),
  salaryCurrencyName: z.string().trim().min(1).max(40).optional(),
  housingAllowance: optionalAmount,
  otherAllowances: optionalAmount,
  revisionBasicSalary: optionalAmount,
  revisionHousingAllowance: optionalAmount,
  revisionOtherAllowances: optionalAmount,
  revisionTotalMonthlySalary: optionalAmount,
  salaryApprovalDesignation: z.string().max(120).optional(),
  airTicketFrequencyYears: z.enum(['1', '2']).optional(),
  probationNoticeMonths: z.enum(['1', '2']).optional(),
  postConfirmationNoticeDays: z.enum(['30', '60', '90']).optional(),
  acceptanceDeadline: z.string().optional(),
  ceoDate: z.string().optional(),
  employeeAcknowledgementName: z.string().max(120).optional(),
  jobDescription: z.string().max(5000).optional(),
}).superRefine((value, ctx) => {
  const requireField = (field, label) => {
    if (value[field] === undefined || value[field] === '') ctx.addIssue({ code: 'custom', path: [field], message: `${label} is required.` })
  }
  const equalSum = (fields, total, path, message) => {
    if (fields.every(field => typeof value[field] === 'number') && Math.round(fields.reduce((sum, field) => sum + value[field], 0) * 100) !== Math.round(value[total] * 100)) {
      ctx.addIssue({ code: 'custom', path: [path], message })
    }
  }
  requireField('basicSalary', 'Basic salary')
  requireField('totalMonthlySalaryInWords', 'Salary in words')
  if (value.company === 'FLGT') {
    requireField('otherAllowance', 'Other allowance')
    requireField('noticePeriodDays', 'Notice period')
    equalSum(['basicSalary', 'otherAllowance'], 'totalMonthlySalary', 'basicSalary', 'Basic salary and allowance must equal total monthly salary.')
  } else {
    requireField('housingAllowance', 'Housing allowance')
    requireField('otherAllowances', 'Other allowances')
    requireField('acceptanceDeadline', 'Offer acceptance deadline')
    requireField('airTicketFrequencyYears', 'Air-ticket frequency')
    requireField('probationNoticeMonths', 'Probation notice period')
    requireField('postConfirmationNoticeDays', 'Post-confirmation notice period')
    equalSum(['basicSalary', 'housingAllowance', 'otherAllowances'], 'totalMonthlySalary', 'basicSalary', 'Salary components must equal total monthly salary.')
    const revisionFields = ['revisionBasicSalary', 'revisionHousingAllowance', 'revisionOtherAllowances', 'revisionTotalMonthlySalary']
    const supplied = revisionFields.filter(field => value[field] !== undefined).length
    if (supplied > 0 && supplied < revisionFields.length) {
      ctx.addIssue({ code: 'custom', path: ['revisionBasicSalary'], message: 'Enter all revision salary values or leave them blank.' })
    } else if (supplied === revisionFields.length) {
      equalSum(revisionFields.slice(0, 3), 'revisionTotalMonthlySalary', 'revisionBasicSalary', 'Revision components must equal the revision total.')
    }
  }
})

const empty = {
  company: 'FLGT', offerDate: '', employeeName: '', salutation: '', nationality: '', passportNumber: '', mobile: '', email: '', designation: '',
  totalMonthlySalary: '', basicSalary: '', otherAllowance: '', totalMonthlySalaryInWords: '', noticePeriodDays: '', acceptanceName: '', acceptanceDate: '', dateOfJoining: '',
  jobTitle: '', department: '', reportingTo: '', experienceLevel: '', rolePurpose: '', keyResponsibilities: '', performanceMeasures: '', requirements: '',
  salaryCurrency: 'AED', salaryCurrencyName: 'UAE Dirhams', housingAllowance: '', otherAllowances: '', revisionBasicSalary: '', revisionHousingAllowance: '',
  revisionOtherAllowances: '', revisionTotalMonthlySalary: '', salaryApprovalDesignation: 'COO / Line Manager', airTicketFrequencyYears: '1',
  probationNoticeMonths: '1', postConfirmationNoticeDays: '30', acceptanceDeadline: '', ceoDate: '', employeeAcknowledgementName: '', jobDescription: '',
}

function Field({ label, name, register, error, type = 'text', placeholder, required = false, multiline = false, hint }) {
  const id = `field-${name}`
  return <label className={`form-field${multiline ? ' form-field-wide' : ''}${error ? ' has-error' : ''}`} htmlFor={id}>
    <span className="field-label">{label}{required ? <b aria-hidden="true"> *</b> : <small> Optional</small>}</span>
    {multiline ? <textarea id={id} rows={4} placeholder={placeholder} {...register(name)} aria-invalid={Boolean(error)} aria-describedby={error ? `${id}-error` : undefined} />
      : <input id={id} type={type} step={type === 'number' ? '0.01' : undefined} placeholder={placeholder} {...register(name)} aria-invalid={Boolean(error)} aria-describedby={error ? `${id}-error` : undefined} />}
    {hint && <span className="field-hint">{hint}</span>}
    {error && <span className="field-error" id={`${id}-error`}>{error.message}</span>}
  </label>
}

function Section({ title, description, children }) {
  return <section className="form-section"><div className="form-section-heading"><h2>{title}</h2><p>{description}</p></div><div className="form-grid">{children}</div></section>
}

export default function GenerateOfferLetter() {
  const [result, setResult] = useState(null)
  const [pdfUrl, setPdfUrl] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const form = useForm({ resolver: zodResolver(schema), defaultValues: empty, mode: 'onSubmit' })
  const { register, handleSubmit, formState: { errors }, watch, reset } = form
  const company = watch('company')

  useEffect(() => () => { if (pdfUrl) URL.revokeObjectURL(pdfUrl) }, [pdfUrl])

  async function onSubmit(values) {
    setLoading(true); setError('')
    try {
      const payload = { ...values }
      for (const key of ['totalMonthlySalary', 'basicSalary', 'otherAllowance', 'housingAllowance', 'otherAllowances', 'revisionBasicSalary', 'revisionHousingAllowance', 'revisionOtherAllowances', 'revisionTotalMonthlySalary']) {
        payload[key] = values[key] === '' || values[key] === undefined ? null : Number(values[key])
      }
      for (const key of ['acceptanceName', 'acceptanceDate', 'dateOfJoining', 'jobTitle', 'department', 'reportingTo', 'experienceLevel', 'rolePurpose', 'keyResponsibilities', 'performanceMeasures', 'requirements', 'salaryCurrency', 'salaryCurrencyName', 'totalMonthlySalaryInWords', 'salaryApprovalDesignation', 'airTicketFrequencyYears', 'probationNoticeMonths', 'postConfirmationNoticeDays', 'acceptanceDeadline', 'ceoDate', 'employeeAcknowledgementName', 'jobDescription']) payload[key] = values[key]?.trim() || null
      const generated = await generateOfferLetter(payload)
      const pdf = await fetchGeneratedFile(generated.pdfDownloadUrl)
      const objectUrl = URL.createObjectURL(pdf)
      setPdfUrl(previous => { if (previous) URL.revokeObjectURL(previous); return objectUrl })
      setResult(generated)
    } catch (e) {
      const body = e?.response?.data
      let message = typeof body === 'string' ? body : body?.detail || body?.message || body?.title
      if (body instanceof Blob) message = await body.text()
      setError(message || 'The offer letter could not be generated. Check the backend connection and try again.')
    } finally { setLoading(false) }
  }

  async function download(url, extension) {
    setError('')
    try {
      const blob = await fetchGeneratedFile(url)
      const objectUrl = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = objectUrl; anchor.download = `offer-letter-${result.id}.${extension}`
      document.body.appendChild(anchor); anchor.click(); anchor.remove(); URL.revokeObjectURL(objectUrl)
    } catch { setError(`The ${extension.toUpperCase()} download failed. Please try again.`) }
  }

  function startAnother() {
    if (pdfUrl) URL.revokeObjectURL(pdfUrl)
    setPdfUrl(''); setResult(null); setError(''); reset(empty)
  }

  if (result) return <div className="generation-result">
    <button className="back-link" type="button" onClick={() => setResult(null)}><ArrowLeft size={16} /> Back to offer details</button>
    <div className="success-banner"><CheckCircle2 size={22} /><div><h1>Offer letter generated</h1><p>Reference <strong>{result.offerReference}</strong> · Your {result.offerReference.startsWith('TFLF/') ? 'Frank Foods factory' : 'FLGT'} offer letter is ready. Preview the generated PDF below or download either file.</p></div><button type="button" className="button button-secondary" onClick={startAnother}><RefreshCw size={15} /> New offer letter</button></div>
    <div className="preview-toolbar"><div><FileText size={17} /><strong>Generated offer letter</strong></div><div className="button-row"><button type="button" className="button button-secondary" onClick={() => download(result.pdfDownloadUrl, 'pdf')}><Download size={15} /> Download PDF</button><button type="button" className="button button-primary" onClick={() => download(result.docxDownloadUrl, 'docx')}><Download size={15} /> Download DOCX</button></div></div>
    {error && <div className="form-alert" role="alert"><AlertCircle size={17} />{error}</div>}
    <iframe className="pdf-preview" src={pdfUrl} title="Generated offer letter PDF preview" />
  </div>

  return <div className="generation-page">
    <div className="eyebrow">FRANK HOLDINGS · DOCUMENT WORKFLOW</div><h1>Generate offer letter</h1><p className="page-subtitle">Complete the details below using the selected company’s approved DOCX template.</p>
    <div className="workflow-note"><FileText size={18} /><span><strong>Template formatting is preserved</strong><small>The completed document is generated from the selected company’s original master template.</small></span></div>
    {error && <div className="form-alert" role="alert"><AlertCircle size={17} />{error}</div>}
    <form onSubmit={handleSubmit(onSubmit)} noValidate>
      <Section title="Company and template" description="Choose a company with a configured offer letter template.">
        <label className="form-field" htmlFor="field-company"><span className="field-label">Company <b>*</b></span><select id="field-company" {...register('company')}><option value="FLGT">Frank Legacy General Trading L.L.C. — Dubai</option><option value="FRANK_FOODS">Frank Foods — Factory</option></select></label>
        <label className="form-field" htmlFor="field-template"><span className="field-label">Offer letter template</span><select id="field-template" disabled><option>{company === 'FLGT' ? 'FLGT Offer Letter — Master Template' : 'Frank Foods Factory — Master Template'}</option></select></label>
      </Section>
      <Section title="Employee information" description="Enter the employee details that appear in the offer letter.">
        <Field label="Offer date" name="offerDate" register={register} error={errors.offerDate} type="date" required />
        <Field label="Employee name" name="employeeName" register={register} error={errors.employeeName} placeholder="Full name as shown on passport" required />
        <label className="form-field" htmlFor="field-salutation"><span className="field-label">Salutation <b>*</b></span><select id="field-salutation" {...register('salutation')}><option value="">Select salutation</option><option value="Mr">Mr</option><option value="Ms">Ms</option></select>{errors.salutation && <span className="field-error">Select a salutation.</span>}</label>
        <Field label="Nationality" name="nationality" register={register} error={errors.nationality} required />
        <Field label="Passport number" name="passportNumber" register={register} error={errors.passportNumber} required />
        <Field label="Mobile" name="mobile" register={register} error={errors.mobile} placeholder="+971 …" required />
        <Field label="Email address" name="email" register={register} error={errors.email} type="email" required />
      </Section>
      {company === 'FLGT' ? <>
        <Section title="Offer and compensation" description="Provide the offer terms and salary breakdown.">
          <Field label="Designation" name="designation" register={register} error={errors.designation} required />
          <label className="form-field" htmlFor="field-noticePeriodDays"><span className="field-label">Notice period <b>*</b></span><select id="field-noticePeriodDays" {...register('noticePeriodDays')}><option value="">Select notice period</option><option value="30">30 days</option><option value="60">60 days</option></select>{errors.noticePeriodDays && <span className="field-error">Select 30 or 60 days.</span>}</label>
          <Field label="Total monthly salary (AED)" name="totalMonthlySalary" register={register} error={errors.totalMonthlySalary} type="number" placeholder="0.00" required />
          <Field label="Basic salary (AED)" name="basicSalary" register={register} error={errors.basicSalary} type="number" placeholder="0.00" required />
          <Field label="Other allowance (AED)" name="otherAllowance" register={register} error={errors.otherAllowance} type="number" placeholder="0.00" required />
          <Field label="Total monthly salary in words" name="totalMonthlySalaryInWords" register={register} error={errors.totalMonthlySalaryInWords} placeholder="As written in the offer" required />
        </Section>
        <Section title="Position and job description" description="Optional details populate the labeled position table and Annexure 1. Fixed duties in the template remain in place.">
          <Field label="Job title" name="jobTitle" register={register} error={errors.jobTitle} />
          <Field label="Department" name="department" register={register} error={errors.department} />
          <Field label="Reports to" name="reportingTo" register={register} error={errors.reportingTo} />
          <Field label="Experience level" name="experienceLevel" register={register} error={errors.experienceLevel} />
          <Field label="Date of joining" name="dateOfJoining" register={register} error={errors.dateOfJoining} type="date" />
          <Field label="Role purpose" name="rolePurpose" register={register} error={errors.rolePurpose} multiline placeholder="Describe the purpose of this role." />
          <Field label="Key responsibilities" name="keyResponsibilities" register={register} error={errors.keyResponsibilities} multiline placeholder="Enter one responsibility per line." hint="One line becomes one bullet in the generated job description." />
          <Field label="Performance measures" name="performanceMeasures" register={register} error={errors.performanceMeasures} multiline placeholder="Enter one measure per line." />
          <Field label="Requirements" name="requirements" register={register} error={errors.requirements} multiline placeholder="Enter one requirement per line." />
        </Section>
        <Section title="Employee acceptance" description="Acceptance name and date are optional. Signature remains for manual signing.">
          <Field label="Acceptance name" name="acceptanceName" register={register} error={errors.acceptanceName} />
          <Field label="Acceptance date" name="acceptanceDate" register={register} error={errors.acceptanceDate} type="date" />
        </Section>
      </> : <>
        <Section title="Offer and position" description="Enter the Frank Foods role details. The factory work location remains as specified in the master template.">
          <Field label="Designation" name="designation" register={register} error={errors.designation} required />
          <Field label="Department" name="department" register={register} error={errors.department} required />
          <Field label="Reporting to" name="reportingTo" register={register} error={errors.reportingTo} required />
          <Field label="Date of joining" name="dateOfJoining" register={register} error={errors.dateOfJoining} type="date" />
        </Section>
        <Section title="Remuneration" description="Enter initial and, if approved, revised amounts. Initial components must add up to gross salary; this form does not calculate percentages.">
          <Field label="Currency code" name="salaryCurrency" register={register} error={errors.salaryCurrency} required />
          <Field label="Currency name" name="salaryCurrencyName" register={register} error={errors.salaryCurrencyName} required />
          <Field label="Gross monthly salary" name="totalMonthlySalary" register={register} error={errors.totalMonthlySalary} type="number" required />
          <Field label="Salary in words" name="totalMonthlySalaryInWords" register={register} error={errors.totalMonthlySalaryInWords} required />
          <Field label="Initial basic salary" name="basicSalary" register={register} error={errors.basicSalary} type="number" required />
          <Field label="Initial housing allowance" name="housingAllowance" register={register} error={errors.housingAllowance} type="number" required />
          <Field label="Initial other allowances, including transport" name="otherAllowances" register={register} error={errors.otherAllowances} type="number" required />
          <Field label="Revision basic salary" name="revisionBasicSalary" register={register} error={errors.revisionBasicSalary} type="number" />
          <Field label="Revision housing allowance" name="revisionHousingAllowance" register={register} error={errors.revisionHousingAllowance} type="number" />
          <Field label="Revision other allowances" name="revisionOtherAllowances" register={register} error={errors.revisionOtherAllowances} type="number" />
          <Field label="Revision total monthly salary" name="revisionTotalMonthlySalary" register={register} error={errors.revisionTotalMonthlySalary} type="number" />
        </Section>
        <Section title="Offer policies and approvals" description="Defaults match the supplied template and can be changed for this offer.">
          <Field label="Salary revision approval designation" name="salaryApprovalDesignation" register={register} error={errors.salaryApprovalDesignation} />
          <label className="form-field" htmlFor="field-airTicketFrequencyYears"><span className="field-label">Air-ticket entitlement <b>*</b></span><select id="field-airTicketFrequencyYears" {...register('airTicketFrequencyYears')}><option value="1">Every 1 year</option><option value="2">Every 2 years</option></select></label>
          <label className="form-field" htmlFor="field-probationNoticeMonths"><span className="field-label">Probation notice to join another UAE employer <b>*</b></span><select id="field-probationNoticeMonths" {...register('probationNoticeMonths')}><option value="1">1 month</option><option value="2">2 months</option></select></label>
          <label className="form-field" htmlFor="field-postConfirmationNoticeDays"><span className="field-label">Post-confirmation termination notice <b>*</b></span><select id="field-postConfirmationNoticeDays" {...register('postConfirmationNoticeDays')}><option value="30">30 days</option><option value="60">60 days</option><option value="90">90 days</option></select></label>
          <Field label="Offer acceptance deadline" name="acceptanceDeadline" register={register} error={errors.acceptanceDeadline} type="date" required />
          <Field label="CEO date" name="ceoDate" register={register} error={errors.ceoDate} type="date" />
        </Section>
        <Section title="Appendix A — Job description" description="Each non-empty responsibility line becomes a bullet. Existing working conditions remain unchanged.">
          <Field label="Job title" name="jobTitle" register={register} error={errors.jobTitle} />
          <Field label="Job description" name="jobDescription" register={register} error={errors.jobDescription} multiline placeholder="Describe the purpose and main duties of the job." />
          <Field label="Key responsibilities and duties" name="keyResponsibilities" register={register} error={errors.keyResponsibilities} multiline placeholder="Enter one responsibility per line." />
        </Section>
        <Section title="Employee acceptance and acknowledgement" description="Names may be populated; signature and date fields remain blank for manual signing.">
          <Field label="Acceptance name (defaults to employee name)" name="acceptanceName" register={register} error={errors.acceptanceName} />
          <Field label="Appendix acknowledgement name (defaults to employee name)" name="employeeAcknowledgementName" register={register} error={errors.employeeAcknowledgementName} />
        </Section>
      </>}
      {Object.keys(errors).length > 0 && <div className="form-alert" role="alert"><AlertCircle size={17} />Review the highlighted fields and correct the validation messages before generating.</div>}
      <div className="form-actions"><span>Required fields are marked with an asterisk.</span><button className="button button-primary" type="submit" disabled={loading}>{loading ? <><LoaderCircle size={16} className="spinner" /> Generating…</> : 'Generate offer letter'}</button></div>
    </form>
  </div>
}
