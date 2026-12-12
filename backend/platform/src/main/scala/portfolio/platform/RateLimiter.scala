package portfolio.platform

import java.util.concurrent.ConcurrentHashMap

/** Sliding-window limiter kept in memory: at most `max` hits per `windowSeconds` for each key. */
final class RateLimiter(max: Int, windowSeconds: Int, now: () => Long = () => System.currentTimeMillis()):
  private val hits = ConcurrentHashMap[String, Vector[Long]]()

  /** Returns None when allowed, or Some(secondsToWait) when the key is over its limit. */
  def check(key: String): Option[Int] =
    val t = now()
    val windowMs = windowSeconds * 1000L
    var wait: Option[Int] = None
    hits.compute(key, (_, old) => {
      val recent = Option(old).getOrElse(Vector.empty).filter(_ > t - windowMs)
      if recent.size >= max then
        wait = Some(((recent.head + windowMs - t) / 1000L).toInt.max(1))
        recent
      else recent :+ t
    })
    wait
