import { describe, expect, it } from 'vitest'
import { normalizarId } from './id'

describe('normalizarId', () => {
  it('acepta enteros positivos', () => {
    expect(normalizarId(4)).toBe(4)
    expect(normalizarId('7')).toBe(7)
  })

  it('rechaza valores inválidos', () => {
    expect(normalizarId(0)).toBeNull()
    expect(normalizarId(-1)).toBeNull()
    expect(normalizarId(1.5)).toBeNull()
    expect(normalizarId('abc')).toBeNull()
    expect(normalizarId(null)).toBeNull()
  })
})
