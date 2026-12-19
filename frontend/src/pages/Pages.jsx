import { useEffect, useState } from 'react'
import { ArrowUpRight, FilePlus2, FileText, Files, Building2, CircleHelp } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getApiHealth } from '../api/client.js'

const sections = {
  companies: { title: 'Companies', description: 'Companies supported by the offer letter workflow.', icon: Building2 },
  templates: { title: 'Templates', description: 'Offer letter templates will be configured in a later milestone.', icon: FileText },
  generate: { title: 'Generate offer letter', description: 'Prepare an FLGT or Frank Foods Factory offer letter from its master template.', icon: FilePlus2 },
  documents: { title: 'Generated documents', description: 'Generated offer letters will appear here when generation is implemented.', icon: Files },
  settings: { title: 'Settings', description: 'Workspace settings will be added when required.', icon: CircleHelp },
}

export function Dashboard() {
  const [health, setHealth] = useState('Checking connection')
  useEffect(() => {
    let active = true
    getApiHealth().then(() => active && setHealth('Connected')).catch(() => active && setHealth('Backend unavailable'))
    return () => { active = false }
  }, [])

  return <>
    <div className="welcome-row"><div><div className="eyebrow">FRANK HOLDINGS · HR WORKSPACE</div><h1>Good morning</h1><p className="page-subtitle">Your starting point for company documents and offer letters.</p></div><div className="date-chip">DOCUMENT BUILDER</div></div>
    <div className="notice"><span className="notice-icon"><CircleHelp size={18} /></span><span><strong>Offer letter generation is ready</strong><small>Generate an offer letter using the FLGT or Frank Foods Factory master template.</small></span></div>
    <section className="section-block"><div className="section-heading"><div><h2>Companies</h2><p>Initial companies planned for the HR workflow</p></div><Link className="text-link" to="/companies">View companies <ArrowUpRight size={15} /></Link></div>
      <div className="company-grid"><article className="company-card"><div className="company-card-icon orange"><Building2 size={19} /></div><div className="company-tag">FACTORY</div><h3>Frank Foods</h3><p>Factory operations</p><div className="company-card-footer"><span className="status-dot" />Factory offer letter available</div></article><article className="company-card"><div className="company-card-icon blue"><Building2 size={19} /></div><div className="company-tag">DUBAI</div><h3>Frank Legacy General Trading</h3><p>Dubai trading company</p><div className="company-card-footer"><span className="status-dot" />FLGT offer letter available</div></article></div>
    </section>
    <section className="section-block quick-section"><div className="section-heading"><div><h2>Offer letters</h2><p>Generate a document using either configured company template</p></div></div><Link className="quick-card quick-card-link" to="/generate"><div className="quick-icon"><FilePlus2 size={20} /></div><div className="quick-copy"><strong>Generate offer letter</strong><span>Enter employee and job details, preview the generated PDF, and download the DOCX or PDF.</span></div><span className="coming-soon">START</span></Link></section>
    <footer className="dashboard-footer"><span>Frank Holdings · Document Builder</span><span className="connection-state"><i className={health === 'Connected' ? 'connected' : ''} />{health}</span></footer>
  </>
}

export function PlaceholderPage({ section }) {
  const config = sections[section]
  const Icon = config.icon
  return <div className="placeholder-page"><div className="eyebrow">FRANK HOLDINGS · WORKSPACE</div><div className="placeholder-icon"><Icon size={24} /></div><h1>{config.title}</h1><p>{config.description}</p><span className="coming-soon">FOUNDATION ONLY</span></div>
}
