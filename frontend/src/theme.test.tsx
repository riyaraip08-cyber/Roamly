import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { readFileSync } from 'node:fs'
import { afterEach, describe, expect, it } from 'vitest'
import { ThemeToggle } from './components/ThemeToggle'

// The script index.html runs before the app, executed here as the browser would.
const beforePaint = () => new Function(readFileSync('public/theme.js', 'utf8'))()

afterEach(() => {
  cleanup()
  localStorage.clear()
  delete document.documentElement.dataset.theme
})

describe('theme', () => {
  it('is light until the user chooses otherwise', () => {
    beforePaint()

    expect(document.documentElement.dataset.theme).toBe('light')
  })

  it('switches to dark and back, and is restored on the next visit', () => {
    beforePaint()
    render(<ThemeToggle />)
    const toggle = screen.getByRole('button', { name: 'Dark theme' })

    fireEvent.click(toggle)
    expect(toggle).toHaveAttribute('aria-pressed', 'true')
    expect(document.documentElement.dataset.theme).toBe('dark')

    delete document.documentElement.dataset.theme
    beforePaint()
    expect(document.documentElement.dataset.theme).toBe('dark')

    fireEvent.click(toggle)
    expect(document.documentElement.dataset.theme).toBe('light')
  })
})
