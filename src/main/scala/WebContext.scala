import zio._
import zio.http._
import zio.json._
import net.ruippeixotog.scalascraper.browser.JsoupBrowser
import net.ruippeixotog.scalascraper.dsl.DSL._
import net.ruippeixotog.scalascraper.dsl.DSL.Extract._
import net.ruippeixotog.scalascraper.model.Document
import scala.io.Source
import scala.util.{Try, Using}
import play.api.libs.json.{Json => PlayJson, _}

object WebContext extends ZIOAppDefault {
  
  // URL de l'API OpenSerp (local dans Docker)
  val OPENSERP_URL = "http://openserp:7000/duck/search"
  
  // Modèles de données
  case class SearchResult(rank: Int, url: String, title: String, description: String)
  case class WebContextRequest(topic: String, max_sites: Int, max_chars_per_site: Option[Int])
  case class SiteContent(url: String, content: String)
  case class WebContextResponse(success: Boolean, sites_found: Int, sites: List[SiteContent])
  
  // JSON codecs pour ZIO JSON
  implicit val webContextRequestDecoder: JsonDecoder[WebContextRequest] = DeriveJsonDecoder.gen[WebContextRequest]
  implicit val siteContentEncoder: JsonEncoder[SiteContent] = DeriveJsonEncoder.gen[SiteContent]
  implicit val webContextResponseEncoder: JsonEncoder[WebContextResponse] = DeriveJsonEncoder.gen[WebContextResponse]
  
  // Play JSON pour parser les résultats de recherche
  implicit val searchResultReads: Reads[SearchResult] = PlayJson.reads[SearchResult]
  
  // Route HTTP principale
  val app: HttpApp[Any] = Routes(
    Method.POST / "get_web_context" -> Handler.fromFunctionZIO[Request] { req =>
      (for {
        body <- req.body.asString
        request <- ZIO.fromEither(body.fromJson[WebContextRequest])
          .mapError(_ => new Exception("Invalid JSON"))
        result <- performWebContext(request)
      } yield Response.json(result.toJson))
        .catchAll(_ => ZIO.succeed(Response.internalServerError("Error processing request")))
    },
  ).toHttpApp @@ Middleware.cors
  
  // Logique de scraping
  def performWebContext(request: WebContextRequest): Task[WebContextResponse] = {
    for {
      _ <- ZIO.succeed(println(s"🔍 Search: ${request.topic}"))
      urlsEither <- ZIO.succeed(searchDuckDuckGo(request.topic, request.max_sites))
      urls <- urlsEither match {
        case Right(urls) => ZIO.succeed(urls)
        case Left(error) =>
          ZIO.succeed(println(s"❌ Search error: $error")) *>
          ZIO.fail(new Exception(error))
      }
      contentsEither <- ZIO.succeed(scrapeUrls(urls, request.max_chars_per_site))
      contents <- contentsEither match {
        case Right(contents) => ZIO.succeed(contents)
        case Left(error) =>
          ZIO.succeed(println(s"❌ Scraping error: $error")) *>
          ZIO.fail(new Exception(error))
      }
      sites = contents.map { case (url, content) => SiteContent(url, content) }
      _ <- ZIO.succeed(println(s"✅ Success! ${sites.length} sites scraped"))
    } yield WebContextResponse(success = true, sites_found = sites.length, sites = sites)
  }.catchAll { error =>
    ZIO.succeed(WebContextResponse(success = false, sites_found = 0, sites = List.empty))
  }
  
  def searchDuckDuckGo(query: String, limit: Int): Either[String, List[String]] = Try {
    val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
    val url = s"$OPENSERP_URL?text=$encodedQuery&limit=$limit"
    
    println(s"📡 API call: $url")
    
    Using(Source.fromURL(url)) { source =>
      val json = PlayJson.parse(source.mkString)
      json.as[List[SearchResult]]
        .take(limit)
        .map(_.url)
        .filter(u => u.startsWith("http://") || u.startsWith("https://"))
    }.get
  }.toEither.left.map(_.getMessage)
  
  def scrapeUrls(urls: List[String], maxChars: Option[Int]): Either[String, List[(String, String)]] = Try {
    val browser = JsoupBrowser()
    
    urls.zipWithIndex.flatMap { case (url, index) =>
      println(s"🌐 Scraping site ${index + 1}: $url")
      
      Try {
        val doc = browser.get(url)
        val mainContent = extractMainContent(doc)
        val cleaned = cleanText(mainContent, maxChars)
        (url, cleaned)
      }.toOption
    }
  }.toEither.left.map(_.getMessage)
  
  def extractMainContent(doc: Document): String = {
    // Chercher les zones de contenu principal
    val mainSelectors = List(
      "main", "article", "[role='main']",
      ".content", ".main-content", "#content",
      ".post-content", ".entry-content", ".article-content"
    )
    
    val mainContainer = mainSelectors
      .flatMap(selector => Try(doc >?> element(selector)).toOption.flatten)
      .headOption
    
    val contentElements = mainContainer match {
      case Some(container) => container >> elementList("p, h1, h2, h3, h4, h5, h6, li, blockquote, pre")
      case None => doc >> elementList("p, h1, h2, h3, h4, h5, h6, li, blockquote, pre")
    }
    
    // Structurer en Markdown
    contentElements
      .map { elem =>
        val tag = elem.tagName.toLowerCase
        val text = elem.text.trim
        
        tag match {
          case "h1" => s"\n\n### $text\n"
          case "h2" => s"\n\n#### $text\n"
          case "h3" | "h4" | "h5" | "h6" => s"\n\n##### $text\n"
          case "blockquote" => s"\n> $text\n"
          case "pre" => s"\n```\n$text\n```\n"
          case "li" => s"- $text"
          case "p" if text.length > 30 => s"\n$text\n"
          case _ => text
        }
      }
      .filter(_.trim.nonEmpty)
      .mkString("")
  }
  
  def cleanText(text: String, maxChars: Option[Int]): String = {
    val cleaned = text
      .split("\n")
      .map(_.trim)
      .filter(_.nonEmpty)
      .map(_.replaceAll("\\s+", " "))
      .mkString("\n")
      .replaceAll("\n{4,}", "\n\n\n")
    
    maxChars match {
      case Some(limit) => cleaned.take(limit)
      case None => cleaned
    }
  }
  
 
  // Lancement du serveur
  def run = Server.serve(app).provide(Server.defaultWithPort(8080))
}