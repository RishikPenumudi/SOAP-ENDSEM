import React, { useEffect, useMemo, useState } from 'react'
import { Navigate, Route, Routes, NavLink, useNavigate, useLocation } from 'react-router-dom'
import {
  LayoutDashboard,
  SquareParking,
  CalendarCheck,
  CreditCard,
  LogOut,
  Search,
  Plus,
  Pencil,
  Trash2,
  RefreshCw,
  X,
  Menu,
  CarFront,
  ChevronRight,
  CheckCircle2,
  AlertCircle,
  Wallet
} from 'lucide-react'
import { AuthProvider, useAuth } from './context/AuthContext'
import { slotApi, bookingApi, paymentApi } from './services/api'
import { asArray, getId, fmtDate, fmtMoney, isAvailable, vehicleTypeLabel } from './utils'

const navItems = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/slots', label: 'Parking Slots', icon: SquareParking },
  { to: '/bookings', label: 'Bookings', icon: CalendarCheck },
  { to: '/payments', label: 'Payments', icon: CreditCard }
]

const VEHICLE_TYPES = ['CAR', 'BIKE', 'SUV', 'EV']
const PAYMENT_METHODS = ['UPI', 'CARD', 'NETBANKING', 'WALLET']

const GlobalToastContext = React.createContext(null)
export const useToast = () => React.useContext(GlobalToastContext)

function Toast({ toast, setToast }) {
  useEffect(() => {
    if (!toast) return undefined
    const timer = setTimeout(() => setToast(null), 4000)
    return () => clearTimeout(timer)
  }, [toast, setToast])

  if (!toast) return null
  const Icon = toast.type === 'error' ? AlertCircle : CheckCircle2
  return (
    <div className={`toast ${toast.type || 'success'}`}>
      <Icon size={18} />
      <span>{toast.message}</span>
    </div>
  )
}

function ErrorBox({ error }) {
  if (!error) return null
  return (
    <div className="error-box">
      <AlertCircle size={17} />
      <span>{error}</span>
    </div>
  )
}

function Modal({ title, onClose, children }) {
  return (
    <div className="modal-backdrop" onMouseDown={onClose}>
      <section className="modal" onMouseDown={(e) => e.stopPropagation()}>
        <header>
          <h2>{title}</h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close modal">
            <X size={20} />
          </button>
        </header>
        {children}
      </section>
    </div>
  )
}

function ConfirmDialog({ title, message, confirmLabel = 'Confirm', busy = false, onConfirm, onCancel }) {
  return (
    <Modal title={title} onClose={onCancel}>
      <div className="modal-body">
        <p style={{ margin: '0 0 18px', color: '#4d596d', lineHeight: 1.5 }}>{message}</p>
        <div className="modal-actions">
          <button type="button" className="secondary-btn" onClick={onCancel} disabled={busy}>
            Keep
          </button>
          <button type="button" className="danger-btn" onClick={onConfirm} disabled={busy}>
            {busy ? 'Processing…' : confirmLabel}
          </button>
        </div>
      </div>
    </Modal>
  )
}

function PageHead({ title, subtitle, action }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {action && <div className="head-actions">{action}</div>}
    </div>
  )
}

function Loading() {
  return (
    <div className="loading">
      <RefreshCw size={20} />
      <span>Loading live parking data…</span>
    </div>
  )
}

function LoginPage() {
  const { login } = useAuth()
  const nav = useNavigate()
  const [form, setForm] = useState({ username: '', password: '' })
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      await login(form)
      nav('/dashboard')
    } catch (err) {
      setError(err.userMessage || err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-brand">
        <div className="brand-mark">
          <CarFront size={25} />
        </div>
        <span>ParkFlow</span>
      </div>
      <main className="login-card">
        <div className="login-icon">
          <SquareParking size={28} />
        </div>
        <h1>Welcome back</h1>
        <p>Sign in to manage your parking operations</p>
        <ErrorBox error={error} />
        <form onSubmit={submit}>
          <label>
            Username
            <input
              required
              value={form.username}
              onChange={(e) => setForm({ ...form, username: e.target.value })}
              placeholder="Enter your username"
            />
          </label>
          <label>
            Password
            <input
              required
              type="password"
              value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })}
              placeholder="Enter your password"
            />
          </label>
          <button className="primary-btn login-btn" disabled={loading}>
            {loading ? 'Signing in…' : 'Sign in'}
          </button>
        </form>
      </main>
      <div className="login-footer">Smart Parking Management System</div>
    </div>
  )
}

function Shell() {
  const { logout, user } = useAuth()
  const nav = useNavigate()
  const [menu, setMenu] = useState(false)
  const [toast, setToast] = useState(null)

  const signOut = () => {
    logout()
    nav('/login')
  }

  return (
    <GlobalToastContext.Provider value={{ toast, setToast }}>
      <div className="app-shell">
        <aside className={menu ? 'sidebar open' : 'sidebar'}>
          <div className="brand">
            <div className="brand-mark">
              <CarFront size={23} />
            </div>
            <span>ParkFlow</span>
          </div>
          <nav>
            {navItems.map(({ to, label, icon: Icon }) => (
              <NavLink key={to} to={to} onClick={() => setMenu(false)}>
                <Icon size={20} />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>
          <button className="logout" onClick={signOut}>
            <LogOut size={20} />
            <span>Logout</span>
          </button>
        </aside>
        {menu && <div className="overlay" onClick={() => setMenu(false)} />}
        <div className="main-area">
          <header className="topbar">
            <button className="mobile-menu icon-btn" onClick={() => setMenu(true)} aria-label="Open menu">
              <Menu size={22} />
            </button>
            <div className="topbar-title">
              <span>Parking Operations</span>
              <span className="topbar-subtitle">Microservices Console</span>
            </div>
            <div className="topbar-actions">
              <div className="user-pill">
                <div className="avatar">{(user?.username || 'A').slice(0, 1).toUpperCase()}</div>
                <span>{user?.username || 'Operator'}</span>
              </div>
            </div>
          </header>
          <main className="page">
            <Routes>
              <Route path="dashboard" element={<Dashboard />} />
              <Route path="slots" element={<Slots />} />
              <Route path="bookings" element={<Bookings />} />
              <Route path="payments" element={<Payments />} />
              <Route path="*" element={<Navigate to="dashboard" />} />
            </Routes>
          </main>
        </div>
        <Toast toast={toast} setToast={setToast} />
      </div>
    </GlobalToastContext.Provider>
  )
}

function Dashboard() {
  const nav = useNavigate()
  const [data, setData] = useState({ slots: [], bookings: [], payments: [] })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [s, b, p] = await Promise.all([slotApi.list(), bookingApi.list(), paymentApi.list()])
      setData({
        slots: asArray(s.data),
        bookings: asArray(b.data),
        payments: asArray(p.data)
      })
    } catch (err) {
      setError(err.userMessage)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const slotMap = useMemo(() => {
    const map = new Map()
    data.slots.forEach((s) => map.set(getId(s), s))
    return map
  }, [data.slots])

  const available = data.slots.filter(isAvailable).length
  const occupied = data.slots.length - available
  const occupancyPct = data.slots.length ? Math.round((occupied / data.slots.length) * 100) : 0
  const activeBookings = data.bookings.filter((b) => String(b.status).toUpperCase() === 'BOOKED').length
  const totalRevenue = data.payments
    .filter((p) => String(p.status).toUpperCase() === 'SUCCESS')
    .reduce((sum, p) => sum + (Number(p.amount) || 0), 0)

  const recentBookings = useMemo(
    () =>
      [...data.bookings].sort(
        (a, b) => new Date(b.bookingTime || b.createdAt || 0) - new Date(a.bookingTime || a.createdAt || 0)
      ),
    [data.bookings]
  )

  const recentPayments = useMemo(
    () =>
      [...data.payments].sort(
        (a, b) => new Date(b.paymentTime || b.createdAt || 0) - new Date(a.paymentTime || a.createdAt || 0)
      ),
    [data.payments]
  )

  const capacityByType = useMemo(
    () =>
      VEHICLE_TYPES.map((type) => {
        const list = data.slots.filter((s) => String(s.vehicleType).toUpperCase() === type)
        const free = list.filter(isAvailable).length
        const occ = list.length - free
        const pct = list.length ? Math.round((occ / list.length) * 100) : 0
        return { type, total: list.length, free, occ, pct }
      }),
    [data.slots]
  )

  const cards = [
    ['Total Slots', data.slots.length, `${capacityByType.filter((c) => c.total > 0).length} vehicle categories`, SquareParking, 'blue'],
    ['Available Slots', available, `${100 - occupancyPct}% capacity free`, CheckCircle2, 'green'],
    ['Occupied Slots', occupied, `${occupancyPct}% utilization`, CarFront, 'amber'],
    ['Active Bookings', activeBookings, `${data.bookings.length} total bookings`, CalendarCheck, 'purple'],
    ['Simulated Revenue', fmtMoney(totalRevenue), `DEMO · ${data.payments.length} transactions`, Wallet, 'teal']
  ]

  return (
    <>
      <PageHead
        title="Dashboard"
        subtitle="Real-time overview of parking capacity, active bookings, and simulated revenue"
        action={
          <button className="secondary-btn" onClick={load} disabled={loading}>
            <RefreshCw size={16} />
            Refresh
          </button>
        }
      />
      <ErrorBox error={error} />
      {loading ? (
        <Loading />
      ) : (
        <>
          <section className="stat-grid">
            {cards.map(([label, value, meta, Icon, color]) => (
              <article className="stat-card" key={label}>
                <div className={`stat-icon ${color}`}>
                  <Icon size={21} />
                </div>
                <div>
                  <p>{label}</p>
                  <strong>{value}</strong>
                  <span className="stat-meta">{meta}</span>
                </div>
              </article>
            ))}
          </section>

          <section className="panel">
            <header>
              <h2>Capacity by Vehicle Type</h2>
              <button className="link-btn" onClick={() => nav('/slots')}>
                Manage slots <ChevronRight size={15} />
              </button>
            </header>
            <div className="capacity-grid">
              {capacityByType.map((c) => (
                <div className="capacity-card" key={c.type}>
                  <div className="capacity-top">
                    <strong>{vehicleTypeLabel(c.type)}</strong>
                    <span>
                      {c.occ}/{c.total} occupied
                    </span>
                  </div>
                  <div className="progress-track">
                    <div className="progress-fill" style={{ width: `${c.pct}%` }} />
                  </div>
                  <div className="capacity-sub">{c.free} slots currently open</div>
                </div>
              ))}
            </div>
          </section>

          <section className="dashboard-grid">
            <article className="panel">
              <header>
                <h2>Recent Bookings</h2>
                <div className="panel-actions">
                  <span className="live-badge">Live API</span>
                  <button className="link-btn" onClick={() => nav('/bookings')}>
                    View all <ChevronRight size={15} />
                  </button>
                </div>
              </header>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Booking</th>
                      <th>Customer</th>
                      <th>Slot</th>
                      <th>Vehicle</th>
                      <th>Status</th>
                      <th>Booked At</th>
                    </tr>
                  </thead>
                  <tbody>
                    {recentBookings.slice(0, 6).map((b, i) => {
                      const slot = slotMap.get(b.slotId)
                      return (
                        <tr key={getId(b) || i}>
                          <td>
                            <b>#{getId(b)}</b>
                          </td>
                          <td>{b.ownerName || '—'}</td>
                          <td>{slot ? `${slot.slotNumber} (#${b.slotId})` : `#${b.slotId ?? '—'}`}</td>
                          <td>
                            <span className="mono-tag">{b.vehicleNumber || '—'}</span>
                          </td>
                          <td>
                            <span className={`status ${String(b.status || '').toLowerCase()}`}>{b.status || '—'}</span>
                          </td>
                          <td>{fmtDate(b.bookingTime || b.createdAt)}</td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
                {!recentBookings.length && (
                  <div className="empty">
                    <strong>No bookings yet</strong>
                    Create a booking to assign a vehicle to an available slot.
                  </div>
                )}
              </div>
            </article>

            <article className="panel">
              <header>
                <h2>Recent Simulated Payments</h2>
                <div className="panel-actions">
                  <span className="demo-badge">DEMO ONLY</span>
                  <button className="link-btn" onClick={() => nav('/payments')}>
                    View all <ChevronRight size={15} />
                  </button>
                </div>
              </header>
              <div className="payment-list">
                {recentPayments.slice(0, 6).map((p, i) => (
                  <div className="payment-row" key={getId(p) || i}>
                    <div className="payment-icon">
                      <CreditCard size={18} />
                    </div>
                    <div>
                      <strong>{fmtMoney(p.amount)}</strong>
                      <span>
                        Payment #{getId(p)} · Booking #{p.bookingId ?? '—'} · {p.paymentMethod || 'SIMULATED'}
                      </span>
                      <span>{fmtDate(p.paymentTime || p.createdAt)}</span>
                    </div>
                    <b className={`status ${String(p.status || '').toLowerCase()}`}>{p.status || '—'}</b>
                  </div>
                ))}
                {!recentPayments.length && (
                  <div className="empty">
                    <strong>No simulated payments yet</strong>
                    Record a demo payment from the Payments or Bookings page.
                  </div>
                )}
              </div>
            </article>
          </section>
        </>
      )}
    </>
  )
}

function Slots() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [modalError, setModalError] = useState('')
  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState('all')
  const [typeFilter, setTypeFilter] = useState('ALL')
  const [modal, setModal] = useState(null)
  const [confirmDelete, setConfirmDelete] = useState(null)
  const [form, setForm] = useState({ slotNumber: '', vehicleType: 'CAR', available: true })
  const toast = useToast()

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const r = await slotApi.list()
      setItems(asArray(r.data))
    } catch (err) {
      setError(err.userMessage)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const open = (item = null) => {
    setModalError('')
    setForm(
      item
        ? {
            slotNumber: item.slotNumber ?? '',
            vehicleType: item.vehicleType || 'CAR',
            available: isAvailable(item)
          }
        : { slotNumber: '', vehicleType: 'CAR', available: true }
    )
    setModal(item || {})
  }

  const save = async (e) => {
    e.preventDefault()
    setModalError('')
    if (!form.slotNumber.trim()) {
      setModalError('Slot number is required.')
      return
    }
    setSaving(true)
    const payload = {
      slotNumber: form.slotNumber.trim().toUpperCase(),
      vehicleType: form.vehicleType.trim(),
      available: Boolean(form.available)
    }
    try {
      const existingId = getId(modal)
      if (existingId) {
        await slotApi.update(existingId, payload)
      } else {
        await slotApi.create(payload)
      }
      setModal(null)
      toast?.setToast({ type: 'success', message: 'Parking slot saved successfully' })
      load()
    } catch (err) {
      setModalError(err.userMessage)
    } finally {
      setSaving(false)
    }
  }

  const remove = async () => {
    if (!confirmDelete) return
    setSaving(true)
    try {
      await slotApi.remove(getId(confirmDelete))
      setConfirmDelete(null)
      toast?.setToast({ type: 'success', message: 'Parking slot deleted' })
      load()
    } catch (err) {
      toast?.setToast({ type: 'error', message: err.userMessage })
    } finally {
      setSaving(false)
    }
  }

  const toggle = async (item) => {
    try {
      await slotApi.setAvailability(getId(item), !isAvailable(item))
      toast?.setToast({ type: 'success', message: `Slot ${item.slotNumber} marked ${isAvailable(item) ? 'Occupied' : 'Available'}` })
      load()
    } catch (err) {
      toast?.setToast({ type: 'error', message: err.userMessage })
    }
  }

  const availableCount = items.filter(isAvailable).length
  const occupiedCount = items.length - availableCount

  const filtered = useMemo(
    () =>
      items
        .filter((s) => {
          const text = `${getId(s)} ${s.slotNumber || ''} ${s.vehicleType || ''}`.toLowerCase()
          const matchQuery = text.includes(query.trim().toLowerCase())
          const matchStatus = filter === 'all' || (filter === 'available' ? isAvailable(s) : !isAvailable(s))
          const matchType = typeFilter === 'ALL' || String(s.vehicleType).toUpperCase() === typeFilter
          return matchQuery && matchStatus && matchType
        })
        .sort((a, b) => String(a.slotNumber || '').localeCompare(String(b.slotNumber || ''))),
    [items, query, filter, typeFilter]
  )

  return (
    <>
      <PageHead
        title="Parking Slots"
        subtitle="Manage parking bays, vehicle categories, and live occupancy"
        action={
          <button className="primary-btn" onClick={() => open()}>
            <Plus size={17} />
            Add slot
          </button>
        }
      />
      <ErrorBox error={error} />
      <div className="summary-strip">
        <div className="summary-pill">
          Total slots: <strong>{items.length}</strong>
        </div>
        <div className="summary-pill">
          Available: <strong style={{ color: '#23865a' }}>{availableCount}</strong>
        </div>
        <div className="summary-pill">
          Occupied: <strong style={{ color: '#c84a4a' }}>{occupiedCount}</strong>
        </div>
      </div>

      <div className="toolbar">
        <div className="search">
          <Search size={18} />
          <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search by slot code, ID, or type…" />
        </div>
        <select value={filter} onChange={(e) => setFilter(e.target.value)}>
          <option value="all">All statuses</option>
          <option value="available">Available only</option>
          <option value="occupied">Occupied only</option>
        </select>
        <select value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
          <option value="ALL">All vehicle types</option>
          {VEHICLE_TYPES.map((v) => (
            <option key={v} value={v}>
              {vehicleTypeLabel(v)}
            </option>
          ))}
        </select>
        <button className="icon-btn" onClick={load} title="Refresh slots">
          <RefreshCw size={18} />
        </button>
      </div>

      <section className="panel">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Slot ID</th>
                <th>Slot Number</th>
                <th>Vehicle Type</th>
                <th>Availability</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((s, i) => (
                <tr key={getId(s) || i}>
                  <td>
                    <b>#{getId(s)}</b>
                  </td>
                  <td>
                    <strong>{s.slotNumber || '—'}</strong>
                  </td>
                  <td>
                    <span className="type-pill">{s.vehicleType || '—'}</span>
                  </td>
                  <td>
                    <button
                      type="button"
                      className={`status-toggle ${isAvailable(s) ? 'on' : 'off'}`}
                      onClick={() => toggle(s)}
                      title="Click to toggle slot availability"
                    >
                      <span />
                      {isAvailable(s) ? 'Available' : 'Occupied'}
                    </button>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="icon-btn" title="Edit slot" onClick={() => open(s)}>
                        <Pencil size={16} />
                      </button>
                      <button type="button" className="icon-btn danger" title="Delete slot" onClick={() => setConfirmDelete(s)}>
                        <Trash2 size={16} />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {loading ? (
            <Loading />
          ) : (
            !filtered.length && (
              <div className="empty">
                <strong>No parking slots found</strong>
                Adjust your search or add a new parking slot.
              </div>
            )
          )}
        </div>
      </section>

      {modal && (
        <Modal title={getId(modal) ? 'Edit Parking Slot' : 'Add Parking Slot'} onClose={() => setModal(null)}>
          <form onSubmit={save}>
            <ErrorBox error={modalError} />
            <div className="form-grid">
              <label>
                Slot number
                <input
                  required
                  value={form.slotNumber}
                  onChange={(e) => setForm({ ...form, slotNumber: e.target.value })}
                  placeholder="e.g. A-104"
                />
              </label>
              <label>
                Vehicle type
                <select required value={form.vehicleType} onChange={(e) => setForm({ ...form, vehicleType: e.target.value })}>
                  {VEHICLE_TYPES.map((v) => (
                    <option key={v} value={v}>
                      {v} — {vehicleTypeLabel(v)}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <label className="check-row">
              <input
                type="checkbox"
                checked={form.available}
                onChange={(e) => setForm({ ...form, available: e.target.checked })}
              />
              Available for immediate booking
            </label>
            <div className="modal-actions">
              <button type="button" className="secondary-btn" onClick={() => setModal(null)}>
                Cancel
              </button>
              <button className="primary-btn" disabled={saving}>
                {saving ? 'Saving…' : 'Save slot'}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {confirmDelete && (
        <ConfirmDialog
          title="Delete Parking Slot"
          message={`Delete slot ${confirmDelete.slotNumber} (#${getId(confirmDelete)})? Existing historical bookings referencing this ID will remain unchanged.`}
          confirmLabel="Delete slot"
          busy={saving}
          onConfirm={remove}
          onCancel={() => setConfirmDelete(null)}
        />
      )}
    </>
  )
}

function Bookings() {
  const nav = useNavigate()
  const [items, setItems] = useState([])
  const [slots, setSlots] = useState([])
  const [payments, setPayments] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [modalError, setModalError] = useState('')
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [sortBy, setSortBy] = useState('newest')
  const [modal, setModal] = useState(false)
  const [detail, setDetail] = useState(null)
  const [confirmCancel, setConfirmCancel] = useState(null)
  const [form, setForm] = useState({ slotId: '', ownerName: '', vehicleNumber: '' })
  const toast = useToast()

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [b, s, p] = await Promise.all([bookingApi.list(), slotApi.list(), paymentApi.list()])
      setItems(asArray(b.data))
      setSlots(asArray(s.data))
      setPayments(asArray(p.data))
    } catch (err) {
      setError(err.userMessage)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  const slotMap = useMemo(() => {
    const map = new Map()
    slots.forEach((s) => map.set(getId(s), s))
    return map
  }, [slots])

  const paymentByBookingMap = useMemo(() => {
    const map = new Map()
    payments.forEach((p) => {
      if (!map.has(p.bookingId)) map.set(p.bookingId, p)
    })
    return map
  }, [payments])

  const availableSlots = useMemo(() => slots.filter(isAvailable), [slots])

  const openNewModal = () => {
    setModalError('')
    setForm({ slotId: availableSlots[0] ? String(getId(availableSlots[0])) : '', ownerName: '', vehicleNumber: '' })
    setModal(true)
  }

  const create = async (e) => {
    e.preventDefault()
    setModalError('')
    if (!form.slotId) {
      setModalError('Please select an available parking slot.')
      return
    }
    if (!form.ownerName.trim()) {
      setModalError('Customer / owner name is required.')
      return
    }
    if (!form.vehicleNumber.trim()) {
      setModalError('Vehicle registration number is required.')
      return
    }
    setSaving(true)
    try {
      await bookingApi.create({
        slotId: Number(form.slotId),
        ownerName: form.ownerName.trim(),
        vehicleNumber: form.vehicleNumber.trim().toUpperCase()
      })
      setModal(false)
      toast?.setToast({ type: 'success', message: 'Booking created and slot reserved successfully' })
      load()
    } catch (err) {
      setModalError(err.userMessage)
    } finally {
      setSaving(false)
    }
  }

  const cancelBooking = async () => {
    if (!confirmCancel) return
    setSaving(true)
    try {
      await bookingApi.cancel(getId(confirmCancel))
      setConfirmCancel(null)
      toast?.setToast({ type: 'success', message: `Booking #${getId(confirmCancel)} cancelled and slot released` })
      load()
    } catch (err) {
      toast?.setToast({ type: 'error', message: err.userMessage })
    } finally {
      setSaving(false)
    }
  }

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    const list = items.filter((b) => {
      const slot = slotMap.get(b.slotId)
      const haystack = `${getId(b)} ${b.ownerName || ''} ${b.vehicleNumber || ''} ${b.slotId || ''} ${slot?.slotNumber || ''}`.toLowerCase()
      const matchesQuery = haystack.includes(q)
      const matchesStatus = statusFilter === 'ALL' || String(b.status).toUpperCase() === statusFilter
      return matchesQuery && matchesStatus
    })

    return [...list].sort((a, b) => {
      if (sortBy === 'oldest') {
        return new Date(a.bookingTime || a.createdAt || 0) - new Date(b.bookingTime || b.createdAt || 0)
      }
      if (sortBy === 'id_asc') {
        return Number(getId(a) || 0) - Number(getId(b) || 0)
      }
      if (sortBy === 'owner_asc') {
        return String(a.ownerName || '').localeCompare(String(b.ownerName || ''))
      }
      return new Date(b.bookingTime || b.createdAt || 0) - new Date(a.bookingTime || a.createdAt || 0)
    })
  }, [items, slotMap, query, statusFilter, sortBy])

  const activeCount = items.filter((b) => String(b.status).toUpperCase() === 'BOOKED').length
  const cancelledCount = items.filter((b) => String(b.status).toUpperCase() === 'CANCELLED').length

  return (
    <>
      <PageHead
        title="Bookings"
        subtitle="Create parking reservations, inspect customer details, and manage cancellations"
        action={
          <button className="primary-btn" onClick={openNewModal}>
            <Plus size={17} />
            New booking
          </button>
        }
      />
      <ErrorBox error={error} />

      <div className="summary-strip">
        <div className="summary-pill">
          Total bookings: <strong>{items.length}</strong>
        </div>
        <div className="summary-pill">
          Active (BOOKED): <strong style={{ color: '#23865a' }}>{activeCount}</strong>
        </div>
        <div className="summary-pill">
          Cancelled: <strong style={{ color: '#c84a4a' }}>{cancelledCount}</strong>
        </div>
        <div className="summary-pill">
          Available slots now: <strong>{availableSlots.length}</strong>
        </div>
      </div>

      <div className="toolbar">
        <div className="search">
          <Search size={18} />
          <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search ID, customer, vehicle, or slot…" />
        </div>
        <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
          <option value="ALL">All statuses</option>
          <option value="BOOKED">Active (BOOKED)</option>
          <option value="CANCELLED">Cancelled</option>
        </select>
        <select value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
          <option value="newest">Newest first</option>
          <option value="oldest">Oldest first</option>
          <option value="owner_asc">Customer A–Z</option>
          <option value="id_asc">Booking ID (asc)</option>
        </select>
        <button className="icon-btn" onClick={load} title="Refresh bookings">
          <RefreshCw size={18} />
        </button>
      </div>

      <section className="panel">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Booking ID</th>
                <th>Customer / Owner</th>
                <th>Slot</th>
                <th>Vehicle</th>
                <th>Booking Time</th>
                <th>Status</th>
                <th>Payment</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((b, i) => {
                const slot = slotMap.get(b.slotId)
                const payment = paymentByBookingMap.get(getId(b))
                const isCancelled = String(b.status).toUpperCase() === 'CANCELLED'
                return (
                  <tr key={getId(b) || i}>
                    <td>
                      <b>#{getId(b)}</b>
                    </td>
                    <td>
                      <strong>{b.ownerName || '—'}</strong>
                    </td>
                    <td>
                      <strong>{slot?.slotNumber || `Slot #${b.slotId}`}</strong>
                      <span className="subcell">
                        {slot ? `${slot.vehicleType} · ID #${b.slotId}` : `Slot ID #${b.slotId ?? '—'}`}
                      </span>
                    </td>
                    <td>
                      <span className="mono-tag">{b.vehicleNumber || '—'}</span>
                    </td>
                    <td>{fmtDate(b.bookingTime || b.createdAt)}</td>
                    <td>
                      <span className={`status ${String(b.status || '').toLowerCase()}`}>{b.status || '—'}</span>
                    </td>
                    <td>
                      {payment ? (
                        <span className="status paid">
                          {fmtMoney(payment.amount)} · {payment.paymentMethod}
                        </span>
                      ) : isCancelled ? (
                        <span className="subcell">Not billed</span>
                      ) : (
                        <button
                          type="button"
                          className="link-btn"
                          onClick={() => nav('/payments', { state: { bookingId: String(getId(b)) } })}
                        >
                          Pay (Demo)
                        </button>
                      )}
                    </td>
                    <td>
                      <div className="row-actions">
                        <button type="button" className="icon-btn" title="View booking details" onClick={() => setDetail(b)}>
                          <ChevronRight size={17} />
                        </button>
                        <button
                          type="button"
                          className="icon-btn danger"
                          title={isCancelled ? 'Already cancelled' : 'Cancel booking'}
                          disabled={isCancelled}
                          onClick={() => setConfirmCancel(b)}
                        >
                          <X size={16} />
                        </button>
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
          {loading ? (
            <Loading />
          ) : (
            !filtered.length && (
              <div className="empty">
                <strong>No bookings match your filters</strong>
                Create a new booking or clear the search filter.
              </div>
            )
          )}
        </div>
      </section>

      {modal && (
        <Modal title="Create Parking Booking" onClose={() => setModal(false)}>
          <form onSubmit={create}>
            <ErrorBox error={modalError} />
            <label>
              Available parking slot
              <select required value={form.slotId} onChange={(e) => setForm({ ...form, slotId: e.target.value })}>
                <option value="">
                  {availableSlots.length ? 'Select available slot' : 'No available slots — mark one available first'}
                </option>
                {availableSlots.map((s, i) => (
                  <option key={getId(s) || i} value={getId(s)}>
                    {s.slotNumber} — {vehicleTypeLabel(s.vehicleType)} (Slot #{getId(s)})
                  </option>
                ))}
              </select>
            </label>
            <div className="form-grid">
              <label>
                Customer / Owner name
                <input
                  required
                  value={form.ownerName}
                  onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
                  placeholder="e.g. Ananya Sharma"
                />
              </label>
              <label>
                Vehicle number
                <input
                  required
                  value={form.vehicleNumber}
                  onChange={(e) => setForm({ ...form, vehicleNumber: e.target.value })}
                  placeholder="e.g. TS-09-AB-1234"
                />
              </label>
            </div>
            <div className="modal-actions">
              <button type="button" className="secondary-btn" onClick={() => setModal(false)}>
                Cancel
              </button>
              <button className="primary-btn" disabled={saving || !availableSlots.length}>
                {saving ? 'Creating…' : 'Create booking'}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {detail && (
        <Modal title={`Booking #${getId(detail)}`} onClose={() => setDetail(null)}>
          <div className="detail-grid">
            <div>
              <span>Customer / Owner</span>
              <strong>{detail.ownerName || '—'}</strong>
            </div>
            <div>
              <span>Vehicle Number</span>
              <strong>{detail.vehicleNumber || '—'}</strong>
            </div>
            <div>
              <span>Parking Slot</span>
              <strong>
                {slotMap.get(detail.slotId)?.slotNumber || `Slot #${detail.slotId}`} ({slotMap.get(detail.slotId)?.vehicleType || 'Parking'})
              </strong>
            </div>
            <div>
              <span>Status</span>
              <strong>{detail.status || '—'}</strong>
            </div>
            <div>
              <span>Booked At</span>
              <strong>{fmtDate(detail.bookingTime || detail.createdAt)}</strong>
            </div>
            <div>
              <span>Simulated Payment</span>
              <strong>
                {paymentByBookingMap.get(getId(detail))
                  ? `${fmtMoney(paymentByBookingMap.get(getId(detail)).amount)} (${paymentByBookingMap.get(getId(detail)).paymentMethod})`
                  : 'Not yet recorded'}
              </strong>
            </div>
          </div>
          <div className="modal-body" style={{ paddingTop: 0 }}>
            <div className="modal-actions">
              {String(detail.status).toUpperCase() === 'BOOKED' && !paymentByBookingMap.get(getId(detail)) && (
                <button
                  type="button"
                  className="primary-btn"
                  onClick={() => {
                    const id = String(getId(detail))
                    setDetail(null)
                    nav('/payments', { state: { bookingId: id } })
                  }}
                >
                  Record Simulated Payment
                </button>
              )}
              <button type="button" className="secondary-btn" onClick={() => setDetail(null)}>
                Close
              </button>
            </div>
          </div>
        </Modal>
      )}

      {confirmCancel && (
        <ConfirmDialog
          title="Cancel Booking"
          message={`Cancel Booking #${getId(confirmCancel)} for ${confirmCancel.ownerName || confirmCancel.vehicleNumber}? The assigned parking slot will immediately become available again.`}
          confirmLabel="Cancel booking"
          busy={saving}
          onConfirm={cancelBooking}
          onCancel={() => setConfirmCancel(null)}
        />
      )}
    </>
  )
}

function Payments() {
  const location = useLocation()
  const [items, setItems] = useState([])
  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [modalError, setModalError] = useState('')
  const [query, setQuery] = useState('')
  const [methodFilter, setMethodFilter] = useState('ALL')
  const [sortBy, setSortBy] = useState('newest')
  const [modal, setModal] = useState(false)
  const [detail, setDetail] = useState(null)
  const [lookup, setLookup] = useState('')
  const [lookupResults, setLookupResults] = useState(null)
  const [form, setForm] = useState({ bookingId: '', amount: '120', paymentMethod: 'UPI' })
  const toast = useToast()

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const [p, b] = await Promise.all([paymentApi.list(), bookingApi.list()])
      setItems(asArray(p.data))
      setBookings(asArray(b.data))
    } catch (err) {
      setError(err.userMessage)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
  }, [])

  useEffect(() => {
    if (location.state?.bookingId) {
      setModalError('')
      setForm({
        bookingId: String(location.state.bookingId),
        amount: '150',
        paymentMethod: 'UPI'
      })
      setModal(true)
    }
  }, [location.state])

  const bookingMap = useMemo(() => {
    const map = new Map()
    bookings.forEach((b) => map.set(getId(b), b))
    return map
  }, [bookings])

  const activeBookings = useMemo(
    () => bookings.filter((b) => String(b.status).toUpperCase() === 'BOOKED'),
    [bookings]
  )

  const openModal = () => {
    setModalError('')
    setForm({
      bookingId: activeBookings[0] ? String(getId(activeBookings[0])) : '',
      amount: '150',
      paymentMethod: 'UPI'
    })
    setModal(true)
  }

  const create = async (e) => {
    e.preventDefault()
    setModalError('')
    if (!form.bookingId) {
      setModalError('Please select an active booking.')
      return
    }
    const parsedAmount = Number(form.amount)
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setModalError('Please enter a valid positive simulated amount.')
      return
    }
    setSaving(true)
    try {
      await paymentApi.create({
        bookingId: Number(form.bookingId),
        amount: parsedAmount,
        paymentMethod: form.paymentMethod
      })
      setModal(false)
      toast?.setToast({ type: 'success', message: 'Simulated payment recorded successfully (DEMO)' })
      load()
    } catch (err) {
      setModalError(err.userMessage)
    } finally {
      setSaving(false)
    }
  }

  const lookupById = async () => {
    const trimmed = lookup.trim()
    if (!trimmed) return
    setError('')
    try {
      const r = await paymentApi.get(trimmed)
      setLookupResults(r.data ? [r.data] : [])
    } catch (err) {
      setLookupResults(null)
      setError(err.userMessage)
    }
  }

  const lookupByBooking = async () => {
    const trimmed = lookup.trim()
    if (!trimmed) return
    setError('')
    try {
      const r = await paymentApi.byBooking(trimmed)
      const list = asArray(r.data)
      setLookupResults(list)
      if (!list.length) {
        setError(`No simulated payments found for Booking #${trimmed}.`)
      }
    } catch (err) {
      setLookupResults(null)
      setError(err.userMessage)
    }
  }

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    const list = items.filter((p) => {
      const booking = bookingMap.get(p.bookingId)
      const haystack = `${getId(p)} ${p.bookingId || ''} ${p.paymentMethod || ''} ${p.status || ''} ${booking?.ownerName || ''} ${booking?.vehicleNumber || ''}`.toLowerCase()
      const matchesQuery = haystack.includes(q)
      const matchesMethod = methodFilter === 'ALL' || String(p.paymentMethod).toUpperCase() === methodFilter
      return matchesQuery && matchesMethod
    })

    return [...list].sort((a, b) => {
      if (sortBy === 'oldest') {
        return new Date(a.paymentTime || a.createdAt || 0) - new Date(b.paymentTime || b.createdAt || 0)
      }
      if (sortBy === 'amount_desc') {
        return Number(b.amount || 0) - Number(a.amount || 0)
      }
      if (sortBy === 'amount_asc') {
        return Number(a.amount || 0) - Number(b.amount || 0)
      }
      return new Date(b.paymentTime || b.createdAt || 0) - new Date(a.paymentTime || a.createdAt || 0)
    })
  }, [items, bookingMap, query, methodFilter, sortBy])

  const totalSimulatedAmount = useMemo(
    () => items.reduce((sum, p) => sum + (Number(p.amount) || 0), 0),
    [items]
  )

  return (
    <>
      <PageHead
        title="Payments"
        subtitle="Simulated payment workflow connected to active bookings · DEMO only, no real transactions"
        action={
          <button className="primary-btn" onClick={openModal}>
            <Plus size={17} />
            New simulated payment
          </button>
        }
      />

      <div className="simulated-banner">
        <CreditCard size={18} />
        <span>
          <b>DEMO ENVIRONMENT</b> — All payments recorded here are simulated test records for academic demonstration. No real charges or banking gateways are used.
        </span>
      </div>

      <ErrorBox error={error} />

      <div className="summary-strip">
        <div className="summary-pill">
          Simulated transactions: <strong>{items.length}</strong>
        </div>
        <div className="summary-pill">
          Total simulated volume: <strong>{fmtMoney(totalSimulatedAmount)}</strong>
        </div>
        <div className="summary-pill">
          Eligible active bookings: <strong>{activeBookings.length}</strong>
        </div>
      </div>

      <section className="lookup-panel">
        <label>Retrieve simulated payment by Payment ID or Booking ID</label>
        <div className="lookup-controls">
          <input
            value={lookup}
            onChange={(e) => setLookup(e.target.value)}
            placeholder="Enter numeric Payment ID or Booking ID (e.g. 1)"
          />
          <button type="button" className="secondary-btn" onClick={lookupById}>
            Find by Payment ID
          </button>
          <button type="button" className="secondary-btn" onClick={lookupByBooking}>
            Find by Booking ID
          </button>
          {lookupResults && (
            <button
              type="button"
              className="secondary-btn"
              onClick={() => {
                setLookup('')
                setLookupResults(null)
              }}
            >
              Clear
            </button>
          )}
        </div>
        {lookupResults && lookupResults.length > 0 && (
          <div className="lookup-results">
            {lookupResults.map((p, idx) => {
              const booking = bookingMap.get(p.bookingId)
              return (
                <div className="lookup-result" key={getId(p) || idx}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <b>Payment #{getId(p)}</b>
                    <span className={`status ${String(p.status || '').toLowerCase()}`}>{p.status || 'SUCCESS'} · DEMO</span>
                  </div>
                  <span>
                    {fmtMoney(p.amount)} · {p.paymentMethod || 'SIMULATED'} · Booking #{p.bookingId ?? '—'}
                    {booking ? ` (${booking.ownerName} · ${booking.vehicleNumber})` : ''}
                  </span>
                  <span>{fmtDate(p.paymentTime || p.createdAt)}</span>
                </div>
              )
            })}
          </div>
        )}
      </section>

      <div className="toolbar">
        <div className="search">
          <Search size={18} />
          <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search payment ID, booking, owner, or method…" />
        </div>
        <select value={methodFilter} onChange={(e) => setMethodFilter(e.target.value)}>
          <option value="ALL">All methods</option>
          {PAYMENT_METHODS.map((m) => (
            <option key={m} value={m}>
              {m} (Simulated)
            </option>
          ))}
        </select>
        <select value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
          <option value="newest">Newest first</option>
          <option value="oldest">Oldest first</option>
          <option value="amount_desc">Highest amount</option>
          <option value="amount_asc">Lowest amount</option>
        </select>
        <button className="icon-btn" onClick={load} title="Refresh payments">
          <RefreshCw size={18} />
        </button>
      </div>

      <section className="panel">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Payment ID</th>
                <th>Booking</th>
                <th>Amount</th>
                <th>Method</th>
                <th>Status</th>
                <th>Payment Date</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((p, i) => {
                const booking = bookingMap.get(p.bookingId)
                return (
                  <tr key={getId(p) || i}>
                    <td>
                      <b>#{getId(p)}</b>
                    </td>
                    <td>
                      <strong>Booking #{p.bookingId ?? '—'}</strong>
                      {booking && (
                        <span className="subcell">
                          {booking.ownerName || '—'} · {booking.vehicleNumber || '—'}
                        </span>
                      )}
                    </td>
                    <td>
                      <strong>{fmtMoney(p.amount)}</strong>
                    </td>
                    <td>
                      <span className="method-pill">{p.paymentMethod || 'SIMULATED'}</span>
                    </td>
                    <td>
                      <span className={`status ${String(p.status || '').toLowerCase()}`}>{p.status || '—'}</span>{' '}
                      <span className="demo-badge">DEMO</span>
                    </td>
                    <td>{fmtDate(p.paymentTime || p.createdAt)}</td>
                    <td>
                      <button type="button" className="icon-btn" title="View simulated receipt" onClick={() => setDetail(p)}>
                        <ChevronRight size={17} />
                      </button>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
          {loading ? (
            <Loading />
          ) : (
            !filtered.length && (
              <div className="empty">
                <strong>No simulated payment records match your filters</strong>
                Record a new simulated payment for an active booking.
              </div>
            )
          )}
        </div>
      </section>

      {modal && (
        <Modal title="Record Simulated Payment (DEMO)" onClose={() => setModal(false)}>
          <form onSubmit={create}>
            <div className="simulated-banner" style={{ marginBottom: 14 }}>
              <CreditCard size={17} />
              <span>Simulated payment only — only active BOOKED reservations are eligible.</span>
            </div>
            <ErrorBox error={modalError} />
            <label>
              Active booking
              <select required value={form.bookingId} onChange={(e) => setForm({ ...form, bookingId: e.target.value })}>
                <option value="">
                  {activeBookings.length ? 'Select active booking' : 'No active BOOKED reservations available'}
                </option>
                {activeBookings.map((b, i) => (
                  <option key={getId(b) || i} value={getId(b)}>
                    Booking #{getId(b)} — {b.ownerName || 'Guest'} ({b.vehicleNumber})
                  </option>
                ))}
              </select>
            </label>
            <div className="form-grid">
              <label>
                Amount (INR · Demo)
                <input
                  required
                  type="number"
                  min="1"
                  step="0.01"
                  value={form.amount}
                  onChange={(e) => setForm({ ...form, amount: e.target.value })}
                  placeholder="150.00"
                />
              </label>
              <label>
                Simulated method
                <select
                  required
                  value={form.paymentMethod}
                  onChange={(e) => setForm({ ...form, paymentMethod: e.target.value })}
                >
                  {PAYMENT_METHODS.map((m) => (
                    <option key={m} value={m}>
                      {m} (Simulated)
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <div className="modal-actions">
              <button type="button" className="secondary-btn" onClick={() => setModal(false)}>
                Cancel
              </button>
              <button className="primary-btn" disabled={saving || !activeBookings.length}>
                {saving ? 'Recording…' : 'Process simulated payment'}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {detail && (
        <Modal title={`Simulated Payment #${getId(detail)}`} onClose={() => setDetail(null)}>
          <div className="detail-grid">
            <div>
              <span>Payment Mode</span>
              <strong>DEMO / Simulated</strong>
            </div>
            <div>
              <span>Booking Reference</span>
              <strong>Booking #{detail.bookingId ?? '—'}</strong>
            </div>
            <div>
              <span>Customer / Vehicle</span>
              <strong>
                {bookingMap.get(detail.bookingId)
                  ? `${bookingMap.get(detail.bookingId).ownerName} · ${bookingMap.get(detail.bookingId).vehicleNumber}`
                  : '—'}
              </strong>
            </div>
            <div>
              <span>Amount</span>
              <strong>{fmtMoney(detail.amount)}</strong>
            </div>
            <div>
              <span>Method</span>
              <strong>{detail.paymentMethod || 'SIMULATED'}</strong>
            </div>
            <div>
              <span>Status & Timestamp</span>
              <strong>
                {detail.status || '—'} · {fmtDate(detail.paymentTime || detail.createdAt)}
              </strong>
            </div>
          </div>
          <div className="modal-body" style={{ paddingTop: 0 }}>
            <div className="modal-actions">
              <button type="button" className="secondary-btn" onClick={() => setDetail(null)}>
                Close
              </button>
            </div>
          </div>
        </Modal>
      )}
    </>
  )
}

function Protected() {
  const { isAuthenticated } = useAuth()
  return isAuthenticated ? <Shell /> : <Navigate to="/login" />
}

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/*" element={<Protected />} />
      </Routes>
    </AuthProvider>
  )
}
