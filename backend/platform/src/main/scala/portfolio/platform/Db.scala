package portfolio.platform

import java.net.URI
import java.sql.Connection
import javax.sql.DataSource

import com.zaxxer.hikari.{HikariConfig, HikariDataSource}
import org.flywaydb.core.Flyway

/** Connection pool shared by every Postgres adapter. Adapters only see `withConnection`/`withTransaction`. */
final class Db(val dataSource: HikariDataSource):
  def withConnection[A](f: Connection => A): A =
    val c = dataSource.getConnection
    try f(c) finally c.close()

  def withTransaction[A](f: Connection => A): A =
    val c = dataSource.getConnection
    try
      c.setAutoCommit(false)
      val a = f(c)
      c.commit()
      a
    catch
      case e: Throwable =>
        c.rollback()
        throw e
    finally
      c.setAutoCommit(true)
      c.close()

  def close(): Unit = dataSource.close()

object Db:
  /** Accepts `postgres://user:pass@host:port/db` (Heroku/Railway style) or a JDBC URL. */
  def apply(url: String, user: Option[String], password: Option[String], poolSize: Int): Db =
    val cfg = HikariConfig()
    if url.startsWith("jdbc:") then
      cfg.setJdbcUrl(url)
    else
      val u = URI(url.replaceFirst("^postgresql://", "postgres://"))
      val port = if u.getPort > 0 then u.getPort else 5432
      cfg.setJdbcUrl(s"jdbc:postgresql://${u.getHost}:$port${u.getPath}" + Option(u.getQuery).map("?" + _).getOrElse(""))
      Option(u.getUserInfo).foreach { info =>
        val parts = info.split(":", 2)
        cfg.setUsername(java.net.URLDecoder.decode(parts(0), "UTF-8"))
        if parts.length > 1 then cfg.setPassword(java.net.URLDecoder.decode(parts(1), "UTF-8"))
      }
    user.foreach(cfg.setUsername)
    password.foreach(cfg.setPassword)
    cfg.setMaximumPoolSize(poolSize)
    cfg.setPoolName("portfolio")
    new Db(HikariDataSource(cfg))

/**
 * Runs every module's migrations. Each module ships its own scripts under
 * `db/migration/<module>/` on the classpath; versions are globally ordered (V1_0 core, V1_1 media, ...).
 */
object Migrations:
  def run(ds: DataSource): Int =
    Flyway.configure()
      .dataSource(ds)
      .locations("classpath:db/migration")
      .load()
      .migrate()
      .migrationsExecuted
