import { useKeycloak } from '@react-keycloak/web'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { DashboardPage } from './pages/DashboardPage'
import { AllIncidentsPage } from './pages/AllIncidentsPage'
import { StatisticsPage } from './pages/StatisticsPage'
import { TerrainSelectionPage } from './pages/TerrainSelectionPage'
import { TerrainDashboardPage } from './pages/TerrainDashboardPage'
import { HomePage } from './pages/HomePage'
import './App.css'
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage'
import { AdminVehiclesPage } from './pages/admin/AdminVehiclesPage'
import { AdminCasernesPage } from './pages/admin/AdminCasernesPage'
import { AdminBrigadesPage } from './pages/admin/AdminBrigadesPage'
import { Loader2, ShieldCheck } from 'lucide-react'
import { PrivateRoute } from './components/PrivateRoute'
import { UnauthorizedPage } from './pages/UnauthorizedPage'

function App() {
  const { keycloak, initialized } = useKeycloak()

  if (!initialized) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#0F172A]">
        <div className="flex flex-col items-center gap-4 text-slate-200">
          <Loader2 className="h-10 w-10 animate-spin text-indigo-500" />
          <span className="text-lg font-medium tracking-wide">Initialisation du système...</span>
        </div>
      </div>
    )
  }

  if (!keycloak.authenticated) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center bg-[#0F172A] px-4 py-12 sm:px-6 lg:px-8 relative overflow-hidden">
        {/* Abstract Background */}
        <div className="absolute top-0 left-0 w-full h-full overflow-hidden z-0">
          <div className="absolute -top-20 -left-20 w-96 h-96 bg-indigo-500/20 rounded-full blur-3xl"></div>
          <div className="absolute top-1/2 -right-20 w-80 h-80 bg-purple-500/10 rounded-full blur-3xl"></div>
        </div>

        <div className="w-full max-w-md space-y-8 relative z-10 backdrop-blur-sm bg-slate-800/50 p-8 rounded-2xl border border-slate-700 shadow-2xl">
          <div className="text-center">
            <div className="mx-auto flex h-20 w-20 items-center justify-center rounded-2xl bg-gradient-to-br from-indigo-500 to-purple-600 shadow-lg shadow-indigo-500/30">
              <ShieldCheck className="h-10 w-10 text-white" />
            </div>
            <h2 className="mt-6 text-3xl font-bold tracking-tight text-white">
              PinPon
            </h2>
            <p className="mt-2 text-sm text-slate-400">
              Plateforme de gestion opérationnelle
            </p>
          </div>

          <div className="mt-8">
            <button
              onClick={() => keycloak.login()}
              className="group relative flex w-full justify-center rounded-xl bg-indigo-600 px-4 py-3.5 text-sm font-semibold text-white hover:bg-indigo-500 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-500 shadow-lg shadow-indigo-900/20 transition-all hover:scale-[1.02]"
            >
              <span className="absolute inset-y-0 left-0 flex items-center pl-3">
                <ShieldCheck className="h-5 w-5 text-indigo-200 group-hover:text-white transition-colors" aria-hidden="true" />
              </span>
              Connexion sécurisée
            </button>
          </div>
        </div>
      </div>
    )
  }

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/unauthorized" element={<UnauthorizedPage />} />

        {/* QG Routes - Protected by 'acces_qg' */}
        <Route element={<PrivateRoute roles={['acces_qg']} />}>
          <Route path="/qg" element={<DashboardPage />} />
          <Route path="/qg/incidents" element={<AllIncidentsPage />} />
          <Route path="/qg/stats" element={<StatisticsPage />} />

          {/* Admin Routes */}
          <Route path="/qg/admin" element={<AdminDashboardPage />} />
          <Route path="/qg/admin/vehicules" element={<AdminVehiclesPage />} />
          <Route path="/qg/admin/casernes" element={<AdminCasernesPage />} />
          <Route path="/qg/admin/brigades" element={<AdminBrigadesPage />} />
        </Route>

        {/* Terrain Routes - Protected by 'acces_terrain' */}
        <Route element={<PrivateRoute roles={['acces_terrain']} />}>
          <Route path="/terrain" element={<TerrainSelectionPage />} />
          <Route path="/terrain/view" element={<TerrainDashboardPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}

export default App
