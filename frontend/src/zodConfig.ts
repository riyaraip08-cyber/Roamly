import { z } from 'zod'

// The content security policy forbids eval, so zod must not try to compile validators.
// Imported before anything that defines a schema.
z.config({ jitless: true })
