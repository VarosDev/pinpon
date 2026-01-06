import { useState } from 'react'
import { useKeycloak } from '@react-keycloak/web'
import { Loader2, ShieldCheck, LayoutDashboard } from "lucide-react"
import { Navbar } from '@/components/Navbar'
import viteLogo from '/vite.svg'
import './App.css'

function App() {
  const [count, setCount] = useState(0)
  const { keycloak, initialized } = useKeycloak()
  const [incidents, setIncidents] = useState<any>(null)
  const [isLoadingIncidents, setIsLoadingIncidents] = useState(false)
  const [apiError, setApiError] = useState<string | null>(null)

  const fetchIncidents = async () => {
    setIsLoadingIncidents(true)
    setApiError(null)
    try {
      const response = await fetch('http://localhost:8000/api/incidents', {
        headers: {
          Authorization: `Bearer ${keycloak.token}`
        }
      })

      if (!response.ok) {
        throw new Error(`Erreur HTTP: ${response.status} ${response.statusText}`)
      }

      const data = await response.json()
      setIncidents(data)
    } catch (error: any) {
      console.error("Erreur lors de la récupération des incidents:", error)
      setApiError(error.message || "Une erreur est survenue")
      setIncidents(null)
    } finally {
      setIsLoadingIncidents(false)
    }
  }

  if (!initialized) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <div className="flex items-center gap-2 text-primary">
          <Loader2 className="h-8 w-8 animate-spin" />
          <span className="text-lg font-medium">Chargement...</span>
        </div>
      </div>
    )
  }

  if (!keycloak.authenticated) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center px-4 py-12 sm:px-6 lg:px-8">
        <div className="w-full max-w-md space-y-8">
          <div className="text-center">
            <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-primary/10">
              <ShieldCheck className="h-10 w-10 text-primary" />
            </div>
            <h2 className="mt-6 text-3xl font-bold tracking-tight">
              Bienvenue sur PinPon
            </h2>
            <p className="mt-2 text-sm">
              Votre plateforme sécurisée de gestion d'incidents.
              <br />
              Veuillez vous connecter pour accéder à votre espace.
            </p>
          </div>

          <div className="mt-8">
            <button
              onClick={() => keycloak.login()}
              className="group relative flex w-full justify-center rounded-md bg-primary px-3 py-3 text-sm font-semibold text-white hover:bg-primary/90 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary shadow-lg transition-all"
            >
              <span className="absolute inset-y-0 left-0 flex items-center pl-3">
                <ShieldCheck className="h-5 w-5 text-primary-foreground/70 group-hover:text-primary-foreground" aria-hidden="true" />
              </span>
              Se connecter avec Keycloak
            </button>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen bg-slate-800">
      <Navbar />

      <main className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="mb-8">
          <h1 className="text-2xl font-bold text-amber-50 flex items-center gap-2">
            <LayoutDashboard className="h-6 w-6 text-primary" />
            Tableau de bord
          </h1>
          <p className="mt-1 text-sm text-gray-500">
            Bienvenue dans votre espace personnel.
          </p>
        </div>

        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {/* Incidents Card */}
          <div className="overflow-hidden rounded-lg bg-white shadow hover:shadow-md transition-shadow col-span-full lg:col-span-2">
            <div className="p-5">
              <div className="flex flex-col gap-4">
                <div className="flex items-center justify-between">
                  <h3 className="text-lg font-medium text-gray-900">Incidents</h3>
                  <button
                    onClick={fetchIncidents}
                    disabled={isLoadingIncidents}
                    className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-white hover:bg-primary/90 focus:outline-none focus:ring-2 focus:ring-primary focus:ring-offset-2 disabled:opacity-50"
                  >
                    {isLoadingIncidents ? "Chargement..." : "Charger les incidents"}
                  </button>
                </div>

                {apiError && (
                  <div className="rounded-md bg-red-50 p-4">
                    <div className="flex">
                      <div className="ml-3">
                        <h3 className="text-sm font-medium text-red-800">Erreur API</h3>
                        <div className="mt-2 text-sm text-red-700">
                          <p>{apiError}</p>
                        </div>
                      </div>
                    </div>
                  </div>
                )}

                {incidents && (
                  <div className="text-xs text-gray-500 break-all bg-gray-100 p-2 rounded max-h-60 overflow-y-auto font-mono">
                    <pre>{JSON.stringify(incidents, null, 2)}</pre>
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* Debug Token Card */}
          <div className="overflow-hidden rounded-lg bg-white shadow hover:shadow-md transition-shadow col-span-full lg:col-span-1">
            <div className="p-5">
              <div className="flex flex-col gap-4">
                <h3 className="text-lg font-medium text-gray-900">Keycloak Token</h3>
                <div className="text-xs text-gray-500 break-all bg-gray-100 p-2 rounded max-h-40 overflow-y-auto font-mono">
                  {keycloak.token || "No token available"}
                </div>
              </div>
            </div>
            <div className="bg-gray-50 px-5 py-3">
              <p className="text-xs text-gray-500">
                For debugging purposes
              </p>
            </div>
          </div>

          {/* Intro Card */}
          <div className="overflow-hidden rounded-lg bg-white shadow hover:shadow-md transition-shadow">
            <div className="p-5">
              <div className="flex items-center">
                <div className="flex-shrink-0">
                  <img src={viteLogo} className="h-12 w-12" alt="Vite logo" />
                </div>
                <div className="ml-5 w-0 flex-1">
                  <dl>
                    <dt className="truncate text-sm font-medium text-gray-500">Vite</dt>
                    <dd>
                      <div className="text-lg font-medium text-gray-900">Frontend Tooling</div>
                    </dd>
                  </dl>
                </div>
              </div>
            </div>
            <div className="bg-gray-50 px-5 py-3">
              <div className="text-sm">
                <a href="https://vite.dev" target="_blank" className="font-medium text-primary hover:text-primary/80">
                  View documentation
                </a>
              </div>
            </div>
          </div>

          {/* Interactive Card */}
          <div className="overflow-hidden rounded-lg bg-white shadow hover:shadow-md transition-shadow">
            <div className="p-5">
              <div className="flex flex-col gap-4">
                <h3 className="text-lg font-medium text-gray-900">Interactive Counter</h3>
                <div className="flex items-center justify-between">
                  <div className="text-3xl font-bold text-gray-900">{count}</div>
                  <button
                    onClick={() => setCount((c) => c + 1)}
                    className="rounded-md bg-secondary px-4 py-2 text-sm font-medium text-secondary-foreground hover:bg-secondary/80 focus:outline-none focus:ring-2 focus:ring-primary focus:ring-offset-2 border"
                  >
                    Increment
                  </button>
                </div>
              </div>
            </div>
            <div className="bg-gray-50 px-5 py-3">
              <p className="text-xs text-gray-500">
                Edit <code>src/App.tsx</code> to test HMR
              </p>
            </div>
          </div>
        </div>
      </main>
    </div>
  )
}

export default App
