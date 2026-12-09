"""Pinned RNG shared by every studio app. Kotlin twin lives in the app as `SplitMix64` (code below).
Never use kotlin.random / java.util.Random / SplittableRandom for anything that must be the same on every device:
their algorithms are not pinned across Android versions.

Kotlin (copy exactly):
    fun fnv1a64(s: String): Long {
      var h = -0x340d631b7bdddcdbL            // 0xcbf29ce484222325
      for (b in s.encodeToByteArray()) { h = h xor (b.toLong() and 0xff); h *= 0x100000001b3L }
      return h
    }
    class SplitMix64(var s: Long) {
      fun next(): Long { s += -0x61c8864680b583ebL; var z = s
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31) }
      fun nextInt(bound: Int) = ((next() ushr 1) % bound).toInt()
      fun nextDouble() = (next() ushr 11).toDouble() * (1.0 / (1L shl 53))
    }
"""
M = (1 << 64) - 1

def to_signed(x):
    x &= M
    return x - (1 << 64) if x >> 63 else x

def fnv1a64(s: str) -> int:
    h = 0xcbf29ce484222325
    for b in s.encode('utf-8'):
        h ^= b
        h = (h * 0x100000001b3) & M
    return to_signed(h)

class SplitMix64:
    def __init__(self, seed: int):
        self.s = seed & M
    def next(self) -> int:                      # returns signed 64-bit like Kotlin Long
        self.s = (self.s + 0x9E3779B97F4A7C15) & M
        z = self.s
        z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & M
        z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & M
        return to_signed(z ^ (z >> 31))
    def next_int(self, bound: int) -> int:
        return ((self.next() & M) >> 1) % bound
    def next_double(self) -> float:
        return ((self.next() & M) >> 11) * (1.0 / (1 << 53))

if __name__ == '__main__':
    r = SplitMix64(fnv1a64('2026-12-03'))
    print(fnv1a64('2026-12-03'), [r.next() for _ in range(3)])
