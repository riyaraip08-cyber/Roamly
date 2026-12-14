import * as maplibregl from 'maplibre-gl'
import 'maplibre-gl/dist/maplibre-gl.css'
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?worker&url'
import { useEffect, useRef, useState } from 'react'
import type { Point } from '../utils/geo'
import { useTheme } from '../utils/theme'

maplibregl.setWorkerUrl(workerUrl)

export interface Place extends Point {
  slug: string
  name: string
}

/** Pins for every place, numbered ones for the chosen stops, and a straight line between them. */
export default function MapView({
  places,
  stops,
  onToggle,
  fit = false,
  className = 'h-[28rem] lg:h-[36rem]',
}: {
  places: Place[]
  stops: Place[]
  onToggle: (slug: string) => void
  /** Zoom to the places instead of showing the whole country. */
  fit?: boolean
  className?: string
}) {
  const container = useRef<HTMLDivElement>(null)
  const [map, setMap] = useState<maplibregl.Map | null>(null)

  const theme = useTheme()

  useEffect(() => {
    const created = new maplibregl.Map({
      container: container.current!,
      style: `https://tiles.openfreemap.org/styles/${theme === 'dark' ? 'dark' : 'liberty'}`,
      center: [80, 21],
      zoom: 3.6,
    })
    created.addControl(new maplibregl.NavigationControl(), 'top-right')
    created.on('load', () => {
      created.addSource('route', {
        type: 'geojson',
        data: { type: 'FeatureCollection', features: [] },
      })
      created.addLayer({
        id: 'route',
        type: 'line',
        source: 'route',
        paint: {
          'line-color': theme === 'dark' ? '#e3a585' : '#183d32',
          'line-width': 3,
          'line-dasharray': [2, 1.5],
        },
      })
      setMap(created)
    })
    return () => {
      setMap(null)
      created.remove()
    }
  }, [theme])

  useEffect(() => {
    if (!map) return
    const markers = places.map((place) => {
      const chosen = stops.findIndex((stop) => stop.slug === place.slug)
      const pin = document.createElement('button')
      pin.type = 'button'
      pin.title = place.name
      pin.setAttribute('aria-label', place.name)
      pin.textContent = chosen < 0 ? '' : String(chosen + 1)
      pin.className =
        chosen < 0
          ? 'size-4 cursor-pointer rounded-full border-2 border-surface bg-primary shadow'
          : 'size-7 cursor-pointer rounded-full border-2 border-surface bg-accent text-xs font-bold text-surface shadow'
      pin.addEventListener('click', () => onToggle(place.slug))
      return new maplibregl.Marker({ element: pin })
        .setLngLat([place.longitude, place.latitude])
        .addTo(map)
    })
    map.getSource<maplibregl.GeoJSONSource>('route')?.setData({
      type: 'Feature',
      properties: {},
      geometry: {
        type: 'LineString',
        coordinates: stops.map((stop) => [stop.longitude, stop.latitude]),
      },
    })
    if (fit && places.length > 0) {
      const bounds = new maplibregl.LngLatBounds()
      places.forEach((place) => bounds.extend([place.longitude, place.latitude]))
      // Extra room at the bottom and right keeps pins clear of the map's own controls and credits.
      const padding = { top: 30, bottom: 70, left: 30, right: 60 }
      map.fitBounds(bounds, { padding, maxZoom: 14, duration: 0 })
    }
    return () => markers.forEach((marker) => marker.remove())
  }, [map, places, stops, onToggle, fit])

  return <div ref={container} className={`w-full overflow-hidden rounded-2xl ${className}`} />
}
