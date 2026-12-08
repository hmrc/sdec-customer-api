/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.sdeccustomerapi.controller

import com.nimbusds.jwt.JWTClaimsSet
import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.stream.Materializer
import org.scalatest.matchers.must.Matchers.mustBe
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.http.Status
import play.api.libs.json.{JsObject, JsValue, Json}
import play.api.mvc.AnyContentAsJson
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.sdeccustomerapi.controller.FileController
import uk.gov.hmrc.sdeccustomerapi.infrastructure.{AuthenticatedActionBuilder, TokenValidator}
import uk.gov.hmrc.sdeccustomerapi.model.FileMetadata
import uk.gov.hmrc.sdeccustomerapi.service.FileMetadataService

import java.util.Date
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Success, Try}

class FileControllerSpec extends AnyWordSpec with Matchers {

  private lazy val cc = stubControllerComponents()

  private val jwtValidator = new TokenValidator {
    override def validate(token: String): Try[JWTClaimsSet] = {

      val claimsSet = new JWTClaimsSet.Builder()
        .subject("joe")
        .expirationTime(new Date(1300819380 * 1000L))
        .claim("http://example.com/is_root", true)
        .build()

      Success(claimsSet)
    }
  }

  private lazy val authAction =
    new AuthenticatedActionBuilder(
      cc,
      jwtValidator
    )

  val fileMetadataService: FileMetadataService = new FileMetadataService {
    override def saveFile(fileMetadata: FileMetadata)(using ExecutionContext): Future[FileMetadata] =
      Future.successful(fileMetadata)
  }

  given system: ActorSystem = ActorSystem("test-system")

  given Materializer = Materializer(system)

  val fakeBody: JsObject = Json.obj(
    "filename" -> "someFilename",
    "s3Bucket" -> "someS3Bucket",
    "fileKey"  -> "someFileKey",
    "fileEtag" -> "someFileEtag",
    "fileSize" -> 1,
    "fileType" -> "someFileType"
  )

  val controller: FileController = FileController(cc, authAction, fileMetadataService)

  def fakeRequest(threadRef: String): FakeRequest[AnyContentAsJson] =
    FakeRequest("POST", s"/api/v1/thread/$threadRef/file ")
      .withHeaders("Authorization" -> "Bearer token", "Content-Type" -> "application/json")
      .withJsonBody(fakeBody)

  "saveFile" should {
    "return the file metadata with the given threadRef when given valid body" in {
      val threadRef = "ABC12345123412"
      val request   = fakeRequest("ABC12345123412")

      val result = call(controller.saveFile(threadRef), request)

      status(result)      shouldBe Status.CREATED
      contentType(result) shouldBe Some("application/json")
      contentAsJson(result) mustBe Json.obj("threadReference" -> threadRef) ++ fakeBody
    }

    "return the 400 if given an invalid threadRef" in {
      val threadRef = "invalid_thread_ref"
      val request   = fakeRequest("invalid_thread_ref")

      val result = call(controller.saveFile(threadRef), request)

      status(result) shouldBe Status.BAD_REQUEST
      contentAsJson(result) mustBe Json.obj("message" -> "Invalid thread reference")
    }

    "return the 400 if given invalid body" in {
      val threadRef   = "threadRef1"
      val invalidBody = Json.obj(
        "filename1"   -> "someFilename",
        "s3Bucket123" -> "someS3Bucket"
      )
      val request = fakeRequest("threadRef1")
        .withJsonBody(invalidBody)

      val result = call(controller.saveFile(threadRef), request)

      status(result) shouldBe Status.BAD_REQUEST
    }
  }

}
