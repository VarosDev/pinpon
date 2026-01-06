import { useState } from 'react'
import { useKeycloak } from '@react-keycloak/web'
import { Loader2, ShieldCheck, LayoutDashboard } from "lucide-react"
import { Navbar } from '@/components/Navbar'
import reactLogo from './assets/react.svg'
import viteLogo from '/vite.svg'
import './App.css'

function App() {
  const [count, setCount] = useState(0)
  const { keycloak, initialized } = useKeycloak()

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
          {/* Demo Card 1 */}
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

          {/* Demo Card 2 */}
          <div className="overflow-hidden rounded-lg bg-white shadow hover:shadow-md transition-shadow">
            <div className="p-5">
              <div className="flex items-center">
                <div className="flex-shrink-0">
                  <img src={reactLogo} className="h-12 w-12 animate-spin-slow" alt="React logo" />
                </div>
                <div className="ml-5 w-0 flex-1">
                  <dl>
                    <dt className="truncate text-sm font-medium text-gray-500">React</dt>
                    <dd>
                      <div className="text-lg font-medium text-gray-900">UI Library</div>
                    </dd>
                  </dl>
                </div>
              </div>
            </div>
            <div className="bg-gray-50 px-5 py-3">
              <div className="text-sm">
                <a href="https://react.dev" target="_blank" className="font-medium text-primary hover:text-primary/80">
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
