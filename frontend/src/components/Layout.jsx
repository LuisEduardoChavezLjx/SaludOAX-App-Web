import { useState } from 'react'
import Sidebar from './Sidebar'
import Header from './Header'
import { useAuth } from '../context/AuthContext'

export default function Layout({ title, subtitle, accion, children }) {
    const { user } = useAuth()
    const [menuAbierto, setMenuAbierto] = useState(false)

    return (
        <div className="flex min-h-screen bg-canvas text-ink antialiased">
            <Sidebar rol={user?.rol} abierto={menuAbierto} onCerrar={() => setMenuAbierto(false)} />
            <div className="flex-1 flex flex-col min-w-0">
                <Header title={title} subtitle={subtitle} accion={accion} onAbrirMenu={() => setMenuAbierto(true)} />
                <main className="flex-1 p-4 sm:p-6 lg:p-8 overflow-y-auto">
                    {children}
                </main>
            </div>
        </div>
    )
}
