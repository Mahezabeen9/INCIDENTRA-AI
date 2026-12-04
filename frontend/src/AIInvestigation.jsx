import { authFetch } from './api'
import { useCallback, useEffect, useState } from 'react'
import {
  BrainCircuit,
  RefreshCw,
  Search,
  Sparkles,
  AlertTriangle,
  CheckCircle2,
  Clock3,
  ChevronDown,
  FileSearch,
  ShieldAlert,
} from 'lucide-react'

const API_BASE = import.meta.env.VITE_API_BASE_URL || ''

function getReport(incident) {
  return (
    incident.investigationReport ||
    incident.investigation_report ||
    incident.aiReport ||
    incident.ai_report ||
    incident.report ||
    ''
  )
}

function getStatus(incident) {
  return String(incident.status || 'OPEN').toUpperCase()
}

export default function AIInvestigationPage() {
  const [incidents, setIncidents] = useState([])
  const [loading, setLoading] = useState(true)
  const [investigating, setInvestigating] = useState(null)
  const [selected, setSelected] = useState(null)
  const [search, setSearch] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const loadIncidents = useCallback(async () => {
    setLoading(true)
    setError('')

    try {
      const response = await authFetch(`${API_BASE}/api/incidents`)

      if (!response.ok) {
        throw new Error(`Incidents API returned HTTP ${response.status}`)
      }

      const data = await response.json()
      const records = Array.isArray(data)
        ? data
        : data.content || data.incidents || data.data || []

      setIncidents(records)

      setSelected(previous => {
        if (!previous) return previous

        return records.find(item => item.id === previous.id) || previous
      })
    } catch (err) {
      setError(err.message || 'Unable to load incidents')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    const initialLoad = window.setTimeout(() => {
      loadIncidents()
    }, 0)

    return () => window.clearTimeout(initialLoad)
  }, [loadIncidents])

  const investigate = async incident => {
    setInvestigating(incident.id)
    setSelected(incident)
    setError('')
    setMessage(
      'Qwen AI is investigating this incident. This may take a minute or longer.'
    )

    try {
      const response = await authFetch(
        `${API_BASE}/api/incidents/${incident.id}/investigate`,
        { method: 'POST' }
      )

      const text = await response.text()

      let result

      try {
        result = JSON.parse(text)
      } catch {
        result = { response: text }
      }

      if (!response.ok) {
        throw new Error(
          result.message || result.error || `HTTP ${response.status}: ${text}`
        )
      }

      setMessage('AI investigation completed successfully.')

      await loadIncidents()

      const updated = await authFetch(
        `${API_BASE}/api/incidents/${incident.id}`
      )

      if (updated.ok) {
        setSelected(await updated.json())
      }
    } catch (err) {
      setError(err.message || 'AI investigation failed')
      setMessage('')
    } finally {
      setInvestigating(null)
    }
  }

  const filtered = incidents.filter(incident =>
    `${incident.application || ''} ${incident.description || incident.title || ''} ${incident.id || ''}`
      .toLowerCase()
      .includes(search.toLowerCase())
  )

  const report = selected ? getReport(selected) : ''

  return (
    <div className="space-y-7 pb-10">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <div className="mb-3 flex items-center gap-2 text-xs font-bold tracking-[0.2em] text-violet-400">
            <BrainCircuit size={16} />
            GENERATIVE INTELLIGENCE / AI INVESTIGATION
          </div>

          <h1 className="text-3xl font-bold text-white">
            AI <span className="text-violet-400">Investigation</span>
          </h1>

          <p className="mt-2 text-sm text-slate-400">
            Investigate application incidents with AI-powered root-cause analysis.
          </p>
        </div>

        <button
          onClick={loadIncidents}
          disabled={loading}
          className="flex items-center gap-2 rounded-xl border border-slate-700 bg-slate-900 px-4 py-3 text-sm text-white hover:border-violet-500"
        >
          <RefreshCw size={16} className={loading ? 'animate-spin' : ''} />
          Refresh incidents
        </button>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        {[
          {
            label: 'TOTAL INCIDENTS',
            value: incidents.length,
            icon: ShieldAlert,
            color: 'text-violet-400',
          },
          {
            label: 'OPEN / INVESTIGATING',
            value: incidents.filter(item =>
              ['OPEN', 'INVESTIGATING'].includes(getStatus(item))
            ).length,
            icon: AlertTriangle,
            color: 'text-amber-400',
          },
          {
            label: 'AI REPORTS AVAILABLE',
            value: incidents.filter(item => Boolean(getReport(item))).length,
            icon: CheckCircle2,
            color: 'text-emerald-400',
          },
        ].map(card => {
          const Icon = card.icon

          return (
            <div
              key={card.label}
              className="rounded-2xl border border-slate-800 bg-slate-900/80 p-5"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs text-slate-400">{card.label}</span>
                <Icon size={19} className={card.color} />
              </div>

              <div className={`mt-5 text-3xl font-bold ${card.color}`}>
                {card.value}
              </div>
            </div>
          )
        })}
      </div>

      <div className="rounded-2xl border border-violet-500/20 bg-violet-500/10 p-5">
        <div className="flex items-start gap-3">
          <Sparkles className="mt-1 text-violet-400" size={22} />

          <div>
            <h2 className="font-semibold text-white">
              Generative AI Investigation Engine
            </h2>

            <p className="mt-2 text-sm leading-6 text-slate-300">
              Select an incident to request an AI investigation. The backend
              sends the incident context to the configured Qwen model and
              stores the generated investigation report.
            </p>
          </div>
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-500/30 bg-rose-500/10 p-4 text-sm text-rose-300">
          {error}
        </div>
      )}

      {message && (
        <div className="rounded-xl border border-cyan-500/20 bg-cyan-500/10 p-4 text-sm text-cyan-300">
          {message}
        </div>
      )}

      <div className="grid grid-cols-1 gap-5 xl:grid-cols-2">
        <section className="overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/80">
          <div className="border-b border-slate-800 p-5">
            <h2 className="font-semibold text-white">Incident Queue</h2>

            <p className="mt-1 text-xs text-slate-400">
              Select an incident to inspect or investigate.
            </p>

            <div className="mt-4 flex items-center gap-3 rounded-xl border border-slate-700 bg-slate-950 px-4">
              <Search size={17} className="text-slate-500" />

              <input
                value={search}
                onChange={event => setSearch(event.target.value)}
                placeholder="Search incidents..."
                className="w-full bg-transparent py-3 text-sm text-white outline-none"
              />
            </div>
          </div>

          <div className="max-h-[650px] divide-y divide-slate-800 overflow-y-auto">
            {filtered.map(incident => {
              const isSelected = selected?.id === incident.id
              const status = getStatus(incident)

              return (
                <div
                  key={incident.id}
                  className={`p-5 ${isSelected ? 'bg-violet-500/10' : 'hover:bg-white/[0.02]'}`}
                >
                  <button
                    onClick={() => setSelected(incident)}
                    className="w-full text-left"
                  >
                    <div className="flex items-center justify-between gap-3">
                      <span className="font-semibold text-white">
                        {incident.application || 'Unknown application'}
                      </span>

                      <span className="text-xs text-slate-500">
                        #{incident.id}
                      </span>
                    </div>

                    <p className="mt-2 text-sm text-slate-300">
                      {incident.description ||
                        incident.title ||
                        'No description provided'}
                    </p>

                    <div className="mt-3 flex items-center justify-between">
                      <span className="rounded-lg border border-slate-700 px-2 py-1 text-xs text-slate-400">
                        {status}
                      </span>

                      <ChevronDown size={16} className="text-slate-500" />
                    </div>
                  </button>

                  <button
                    onClick={() => investigate(incident)}
                    disabled={investigating !== null}
                    className="mt-4 flex w-full items-center justify-center gap-2 rounded-xl bg-violet-600 px-4 py-3 text-sm font-semibold text-white hover:bg-violet-500 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {investigating === incident.id ? (
                      <>
                        <RefreshCw size={16} className="animate-spin" />
                        Investigating...
                      </>
                    ) : (
                      <>
                        <BrainCircuit size={16} />
                        {getReport(incident)
                          ? 'Run investigation again'
                          : 'Investigate with AI'}
                      </>
                    )}
                  </button>
                </div>
              )
            })}

            {!loading && filtered.length === 0 && (
              <div className="p-10 text-center text-sm text-slate-400">
                No incidents found.
              </div>
            )}

            {loading && (
              <div className="p-10 text-center text-sm text-slate-400">
                Loading incidents...
              </div>
            )}
          </div>
        </section>

        <section className="min-h-[450px] rounded-2xl border border-slate-800 bg-slate-900/80">
          <div className="border-b border-slate-800 p-5">
            <div className="flex items-center gap-2">
              <FileSearch className="text-violet-400" size={20} />

              <h2 className="font-semibold text-white">
                Investigation Report
              </h2>
            </div>

            <p className="mt-1 text-xs text-slate-400">
              AI-generated incident analysis
            </p>
          </div>

          <div className="p-5">
            {!selected ? (
              <div className="flex min-h-[350px] flex-col items-center justify-center text-center">
                <BrainCircuit size={48} className="text-violet-400" />

                <h3 className="mt-5 font-semibold text-white">
                  Ready to investigate
                </h3>

                <p className="mt-2 max-w-xs text-sm text-slate-400">
                  Select an incident from the queue to view its investigation report.
                </p>
              </div>
            ) : (
              <>
                <div className="rounded-xl border border-slate-800 bg-slate-950/60 p-4">
                  <p className="text-xs text-slate-500">
                    SELECTED INCIDENT
                  </p>

                  <h3 className="mt-2 font-semibold text-white">
                    {selected.application || 'Unknown application'}
                  </h3>

                  <p className="mt-2 text-sm text-slate-300">
                    {selected.description ||
                      selected.title ||
                      'No description provided'}
                  </p>
                </div>

                <div className="mt-5 flex items-center gap-2 text-xs text-cyan-400">
                  <Clock3 size={15} />
                  Investigation may take a minute or longer.
                </div>

                {investigating === selected.id && (
                  <div className="mt-5 rounded-xl border border-violet-500/20 bg-violet-500/10 p-5 text-center">
                    <RefreshCw
                      size={24}
                      className="mx-auto animate-spin text-violet-400"
                    />

                    <p className="mt-3 font-medium text-white">
                      Qwen AI is analysing the incident...
                    </p>

                    <p className="mt-2 text-xs text-slate-400">
                      Please wait while the backend generates the report.
                    </p>
                  </div>
                )}

                {report ? (
                  <div className="mt-5">
                    <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-emerald-400">
                      <CheckCircle2 size={17} />
                      Investigation report available
                    </div>

                    <pre className="max-h-[500px] overflow-auto whitespace-pre-wrap rounded-xl border border-slate-800 bg-slate-950 p-5 text-sm leading-7 text-slate-300">
                      {typeof report === 'string'
                        ? report
                        : JSON.stringify(report, null, 2)}
                    </pre>
                  </div>
                ) : investigating !== selected.id ? (
                  <div className="mt-6 rounded-xl border border-dashed border-slate-700 p-8 text-center">
                    <Sparkles
                      size={30}
                      className="mx-auto text-violet-400"
                    />

                    <p className="mt-3 text-sm text-slate-300">
                      No saved investigation report found for this incident.
                    </p>

                    <p className="mt-2 text-xs text-slate-500">
                      Click Investigate with AI to generate one.
                    </p>
                  </div>
                ) : null}
              </>
            )}
          </div>
        </section>
      </div>
    </div>
  )
}