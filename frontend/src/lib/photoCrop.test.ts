import { expect, test } from 'vitest'
import { initialCrop, moveCrop, zoomCrop } from './photoCrop'

const portrait = { width: 3000, height: 4000 }

test('empieza con el cuadrado más grande, centrado', () => {
  expect(initialCrop(portrait)).toEqual({ x: 0, y: 500, side: 3000 })
  expect(initialCrop({ width: 800, height: 600 })).toEqual({ x: 100, y: 0, side: 600 })
})

test('al moverlo no se sale de la imagen', () => {
  const crop = initialCrop(portrait)
  expect(moveCrop(portrait, crop, 50, -200)).toEqual({ x: 0, y: 300, side: 3000 })
  expect(moveCrop(portrait, crop, 0, -9999).y).toBe(0)
  expect(moveCrop(portrait, crop, 0, 9999).y).toBe(1000)
})

test('el zoom mantiene el centro y al alejar vuelve a entrar en la imagen', () => {
  const near = zoomCrop(portrait, initialCrop(portrait), 2)
  expect(near).toEqual({ x: 750, y: 1250, side: 1500 })

  const corner = moveCrop(portrait, near, 9999, 9999)
  expect(corner).toEqual({ x: 1500, y: 2500, side: 1500 })
  expect(zoomCrop(portrait, corner, 1)).toEqual({ x: 0, y: 1000, side: 3000 })
})
