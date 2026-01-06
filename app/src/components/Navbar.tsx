import { LogOut } from "lucide-react";
import { useKeycloak } from "@react-keycloak/web";

export function Navbar() {
    const { keycloak } = useKeycloak();

    return (
        <nav className="border-b bg-background px-4 py-3 shadow-sm sm:px-6">
            <div className="mx-auto flex max-w-7xl items-center justify-between">
                <div className="flex items-center gap-2">
                    <div className="h-8 w-8 rounded-full bg-primary/10 flex items-center justify-center">
                        <span className="text-xl font-bold text-primary">P</span>
                    </div>
                    <span className="text-lg font-bold tracking-tight">PinPon</span>
                </div>

                <div className="flex items-center gap-4">
                    <span className="text-sm text-muted-foreground hidden sm:inline-block">
                        {keycloak.tokenParsed?.preferred_username || "User"}
                    </span>
                    <button
                        onClick={() => keycloak.logout()}
                        className="inline-flex items-center justify-center whitespace-nowrap rounded-md text-sm font-medium ring-offset-background transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50 border border-input bg-background hover:bg-accent hover:text-accent-foreground h-9 px-4 py-2"
                    >
                        <LogOut className="mr-2 h-4 w-4" />
                        Déconnexion
                    </button>
                </div>
            </div>
        </nav>
    );
}
