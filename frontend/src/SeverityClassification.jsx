import { authFetch } from './api'
import { useEffect,  useState } from 'react'
import { motion } from 'framer-motion'
import {
  BrainCircuit,
  ShieldAlert,
  Activity,
  ArrowRight,
  Loader2,
  CheckCircle2,
  AlertTriangle,
  Cpu,
  Sparkles,
} from 'lucide-react'

const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

const severityConfig = {
  CRITICAL: { color: '#ff657d', background: '#3b202c', description: 'Immediate attention required.' },
  HIGH: { color: '#ff9b70', background: '#38271f', description: 'High-priority application risk detected.' },
  MEDIUM: { color: '#f1c46c', background: '#352f20', description: 'Moderate application risk detected.' },
  LOW: { color: '#6ee0b2', background: '#19332e', description: 'Low application risk detected.' },
}

export default function SeverityClassificationPage() {
  const [application, setApplication] = useState('')
  const [applications, setApplications] = useState([])
  const [appsLoading, setAppsLoading] = useState(true)
  const [appsError, setAppsError] = useState('')
  const [message, setMessage] = useState('')
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false
    const controller = new AbortController()

    const loadApplications = async () => {
      try {
        const response = await authFetch(
          `${API_BASE}/api/applications`,
          { signal: controller.signal }
        )

        if (!response.ok) {
          throw new Error(`HTTP ${response.status}`)
        }

        const data = await response.json()
        const records = Array.isArray(data) ? data : data.applications

        if (!Array.isArray(records)) {
          throw new Error('Invalid application response')
        }

        const activeApps = records.filter(app => app.active === true)

        if (cancelled) return

        setApplications(activeApps)

        if (activeApps.length === 1) {
          setApplication(String(activeApps[0].id))
        }
      } catch (err) {
        if (!cancelled) {
          setAppsError(`Unable to load applications: ${err.message}`)
        }
      } finally {
        if (!cancelled) setAppsLoading(false)
      }
    }

    loadApplications()

    return () => {
      cancelled = true
      controller.abort()
    }
  }, [])

  const classify = async (event) => {
    event.preventDefault()

    if (loading || appsLoading || appsError) return

    if (!applications.some(app => String(app.id) === application) || !message.trim()) {
      setError('Application name and error message are required.')
      return
    }

    setLoading(true)
    setError('')
    setResult(null)

    try {
      const response = await authFetch(`${API_BASE}/api/workspace/incidents/classify`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          applicationId: Number(application),
          message: message.trim(),
        }),
      })

      const data = await response.json()

      if (!response.ok) {
        throw new Error(data.message || data.error || `Server returned HTTP ${response.status}`)
      }

      if (data.status !== 'SUCCESS') {
        throw new Error(data.message || 'Classification was unsuccessful.')
      }

      setResult(data)
    } catch (err) {
      setError(err.message || 'Unable to connect to the classification service.')
    } finally {
      setLoading(false)
    }
  }

  const severity = result?.predicted_severity
  const config = severityConfig[severity] || severityConfig.MEDIUM

  return (
    <div className="dashboard-container" style={{ color: '#edf0ff' }}>
      <style>{`
        .severity-page .severity-hero {
          display:flex;justify-content:space-between;align-items:center;gap:20px;
          padding:24px;border:1px solid #302b4e;border-radius:16px;
          background:linear-gradient(120deg,#1b1932,#111a2a);
          margin-bottom:22px;
        }
        .severity-page .severity-hero h2 {margin:10px 0 7px;font-size:22px}
        .severity-page .severity-hero p {margin:0;color:#969bb0;font-size:13px;line-height:1.6}
        .severity-page .hero-icon {
          width:58px;height:58px;display:grid;place-items:center;
          border:1px solid #514078;border-radius:16px;
          background:#30264c;color:#b99cff;flex-shrink:0;
        }
        .severity-page .model-tag {
          display:inline-flex;align-items:center;gap:7px;color:#b99cff;
          font-size:10px;font-weight:800;letter-spacing:1px;
        }
        .severity-page .classification-grid {
          display:grid;grid-template-columns:minmax(0,1.15fr) minmax(280px,.85fr);
          gap:18px;
        }
        .severity-page .classification-panel {
          padding:23px;border:1px solid #292e43;border-radius:14px;
          background:linear-gradient(145deg,#151a2c,#101423);
        }
        .severity-page .classification-panel h3 {margin:0 0 7px;font-size:16px}
        .severity-page .classification-panel > p {margin:0 0 22px;color:#858ba3;font-size:12px;line-height:1.6}
        .severity-page label {display:block;margin:17px 0 8px;color:#cbd0e3;font-size:12px;font-weight:600}
        .severity-page input,.severity-page textarea {
          box-sizing:border-box;width:100%;border:1px solid #343a55;border-radius:9px;
          background:#0d1120;color:#f1f2fa;padding:12px;font:inherit;font-size:13px;outline:none;
        }
        .severity-page input {height:44px}
        .severity-page textarea {min-height:130px;resize:vertical;line-height:1.6}
        .severity-page input:focus,.severity-page textarea:focus {border-color:#8b6cf0;box-shadow:0 0 0 3px #8b6cf01c}
        .severity-page .classify-button {
          display:flex;justify-content:center;align-items:center;gap:9px;width:100%;
          margin-top:20px;padding:13px;border:0;border-radius:9px;
          background:linear-gradient(100deg,#7955db,#536fe5);
          color:white;font-weight:700;cursor:pointer;
        }
        .severity-page .classify-button:disabled {opacity:.6;cursor:wait}
        .severity-page .error-message {
          margin-top:15px;padding:12px;border:1px solid #653342;
          border-radius:9px;background:#351e2a;color:#ff9aaa;font-size:12px;
        }
        .severity-page .result-placeholder {
          min-height:280px;display:flex;flex-direction:column;
          justify-content:center;align-items:center;text-align:center;
          color:#858ba3;gap:12px;
        }
        .severity-page .result-placeholder svg {color:#7861b5}
        .severity-page .result-placeholder p {max-width:260px;font-size:12px;line-height:1.7}
        .severity-page .result-badge {
          display:inline-flex;align-items:center;gap:8px;
          padding:9px 14px;border-radius:8px;font-size:12px;font-weight:900;
          letter-spacing:1px;margin:18px 0 10px;
        }
        .severity-page .result-description {font-size:12px;color:#a8adc1;margin-bottom:22px}
        .severity-page .score-list {display:grid;gap:13px;margin-top:18px}
        .severity-page .score-heading {display:flex;justify-content:space-between;font-size:11px;color:#aeb3c7;margin-bottom:6px}
        .severity-page .score-track {height:6px;border-radius:10px;background:#292e43;overflow:hidden}
        .severity-page .score-track span {display:block;height:100%;border-radius:10px;background:linear-gradient(90deg,#7955db,#38c9d7)}
        .severity-page .result-meta {display:flex;align-items:center;gap:8px;color:#858ba3;font-size:11px;margin-top:20px}
        .severity-page .model-info {
          display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:13px;margin-top:20px;
        }
        .severity-page .model-info div {
          padding:15px;border:1px solid #292e43;border-radius:11px;background:#121728;
        }
        .severity-page .model-info span {display:block;color:#858ba3;font-size:10px;letter-spacing:.6px}
        .severity-page .model-info strong {display:block;margin-top:8px;color:#e5e7f5;font-size:13px}
        @media(max-width:850px) {
          .severity-page .classification-grid {grid-template-columns:1fr}
          .severity-page .model-info {grid-template-columns:1fr}
        }
      `}</style>

      <div className="welcome-section">
        <div>
          <div className="welcome-label"><BrainCircuit size={14}/> MACHINE LEARNING / INTELLIGENCE</div>
          <h1>Severity <span>Classification</span></h1>
          <p>Classify application failures using INCIDENTRA AI's trained machine learning model.</p>
        </div>
      </div>

      <div className="severity-page">
        <section className="severity-hero">
          <div>
            <div className="model-tag"><Sparkles size={14}/> ML CLASSIFICATION ENGINE</div>
            <h2>Intelligent Severity Assessment</h2>
            <p>Analyze an application error and receive an ML-generated severity prediction with model decision scores.</p>
          </div>
          <div className="hero-icon"><BrainCircuit size={29}/></div>
        </section>

        <div className="classification-grid">
          <section className="classification-panel">
            <h3>Classification Input</h3>
            <p>Select a registered application and describe the failure you want the model to assess.</p>

            <form onSubmit={classify}>
              <label htmlFor="severity-app">Application Name</label>
              <select
                id="severity-app"
                value={application}
                onChange={(e) => {
                  setApplication(e.target.value)
                  setResult(null)
                  setError('')
                }}
                disabled={loading || appsLoading || !!appsError || applications.length === 0}
                required
                style={{
                  width: '100%',
                  padding: '12px',
                  background: '#0f172a',
                  color: '#ffffff',
                  border: '1px solid #334155',
                  borderRadius: '10px'
                }}
              >
                <option value="">
                  {appsLoading ? 'Loading applications...' : 'Select an application'}
                </option>

                {applications.map(app => (
                  <option key={app.id} value={String(app.id)}>
                    {app.name}
                  </option>
                ))}
              </select>

              {appsError && (
                <p style={{color: '#f87171'}}>{appsError}</p>
              )}

              {!appsLoading && !appsError && applications.length === 0 && (
                <p>Register an active application from the Applications page first.</p>
              )}

              <label htmlFor="severity-message">Error Message</label>
              <textarea
                id="severity-message"
                maxLength={5000}
                disabled={loading}
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                placeholder="e.g. Database connection failed repeatedly"
                required
              />

              <button className="classify-button" type="submit" disabled={loading || appsLoading || !!appsError || !application || !message.trim()}>
                {loading ? <Loader2 size={17} className="animate-spin"/> : <Activity size={17}/>}
                {loading ? 'Analyzing error...' : 'Classify Severity'}
                {!loading && <ArrowRight size={16}/>}
              </button>
            </form>

            {error && <div className="error-message"><AlertTriangle size={14} style={{verticalAlign:'middle',marginRight:7}}/>{error}</div>}
          </section>

          <section className="classification-panel">
            <h3>Classification Result</h3>
            <p>ML prediction and decision scores returned by the backend.</p>

            {!result ? (
              <div className="result-placeholder">
                <ShieldAlert size={39}/>
                <strong>Awaiting classification</strong>
                <p>Submit an application error to view its predicted severity and model scores.</p>
              </div>
            ) : (
              <motion.div initial={{opacity:0,y:12}} animate={{opacity:1,y:0}}>
                <div style={{display:'flex',alignItems:'center',gap:8,color:'#6ee0b2',fontSize:11}}>
                  <CheckCircle2 size={15}/> CLASSIFICATION SUCCESSFUL
                </div>

                <div style={{textAlign:'center',padding:'12px 0'}}>
                  <div className="result-badge" style={{color:config.color,background:config.background}}>
                    <ShieldAlert size={17}/> {severity}
                  </div>
                  <div className="result-description">{config.description}</div>
                </div>

                <div className="score-list">
                  {Object.entries(result.decision_scores || {}).map(([label,value]) => {
                    const maxScore = Math.max(...Object.values(result.decision_scores).map(Number))
                    const width = maxScore > 0 ? Math.max(3,Math.max(0,Number(value))/maxScore*100) : 3

                    return (
                      <div key={label}>
                        <div className="score-heading">
                          <strong>{label}</strong>
                          <span>{Number(value).toFixed(4)}</span>
                        </div>
                        <div className="score-track">
                          <span style={{width:`${width}%`}}/>
                        </div>
                      </div>
                    )
                  })}
                </div>

                <div className="result-meta">
                  <Cpu size={14}/> Model: {result.algorithm}
                </div>
                <div className="result-meta">
                  <Activity size={14}/> Application: {result.application}
                </div>
              </motion.div>
            )}
          </section>
        </div>

        <div className="model-info">
          <div><span>CLASSIFICATION ALGORITHM</span><strong>LinearSVC</strong></div>
          <div><span>FEATURE EXTRACTION</span><strong>TF-IDF Vectorization</strong></div>
          <div><span>SUPPORTED CLASSES</span><strong>4 Severity Levels</strong></div>
        </div>
      </div>
    </div>
  )
}