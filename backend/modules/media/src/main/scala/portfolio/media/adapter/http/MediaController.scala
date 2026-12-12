package portfolio.media.adapter.http

import java.security.MessageDigest

import play.api.libs.json.Json
import play.api.mvc.*
import portfolio.media.application.MediaUseCases
import portfolio.media.domain.MediaAsset
import portfolio.platform.{AdminAuth, Http}

final class MediaController(cc: ControllerComponents, media: MediaUseCases, admin: AdminAuth) extends AbstractController(cc):

  def get(slug: String): Action[AnyContent] = Action { request =>
    media.get(slug).fold(Http.error, asset => {
      val etag = "\"" + MessageDigest.getInstance("SHA-1").digest(asset.data).take(10).map("%02x".format(_)).mkString + "\""
      if request.headers.get("If-None-Match").contains(etag) then NotModified
      else Ok(asset.data).as(asset.contentType).withHeaders("ETag" -> etag, "Cache-Control" -> "public, max-age=3600")
    })
  }

  /** Admin: multipart upload with fields `slug`, `alt` and file `file`. */
  def upload: Action[play.api.mvc.MultipartFormData[play.api.libs.Files.TemporaryFile]] =
    admin(parse.multipartFormData(maxLength = 6 * 1024 * 1024)) { request =>
      val form = request.body.dataParts.view.mapValues(_.headOption.getOrElse("")).toMap
      request.body.file("file") match
        case None => BadRequest(Json.obj("error" -> "invalid", "fields" -> Json.obj("file" -> "Missing file")))
        case Some(f) =>
          val bytes = java.nio.file.Files.readAllBytes(f.ref.path)
          val asset = MediaAsset(form.getOrElse("slug", ""), f.filename, f.contentType.getOrElse("application/octet-stream"),
            bytes, form.get("alt").filter(_.nonEmpty))
          Http.created(media.upload(asset).map(s => Json.obj("slug" -> s, "url" -> s"/api/media/$s")))
    }
