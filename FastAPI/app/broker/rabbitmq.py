import pika
import json

RABBITMQ_HOST = "rabbitmq"
QUEUE_NAME = "interventions"

def publish_to_rabbitmq(message: dict):
    connection = pika.BlockingConnection(
        pika.ConnectionParameters(
            host=RABBITMQ_HOST,
            credentials=pika.PlainCredentials("adminrabbit", "P@ssword!")
        )
    )
    channel = connection.channel()

    channel.queue_declare(
        queue=QUEUE_NAME,
        durable=True
    )

    channel.basic_publish(
        exchange="",
        routing_key=QUEUE_NAME,
        body=json.dumps(message),
        properties=pika.BasicProperties(
            delivery_mode=2  # message persistant
        )
    )

    connection.close()
