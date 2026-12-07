import React from 'react'
import ReactDOM from 'react-dom/client'
import '@fontsource/atkinson-hyperlegible/400.css'
import '@fontsource/atkinson-hyperlegible/700.css'
import App from './App.jsx'
import './index.css'
import { aplicarTamanoLetra, leerTamanoLetra } from './utilidades/tamanoLetra'

aplicarTamanoLetra(leerTamanoLetra())

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
